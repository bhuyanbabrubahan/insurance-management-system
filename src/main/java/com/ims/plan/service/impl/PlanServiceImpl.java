package com.ims.plan.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.exception.DuplicateResourceException;
import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.plan.dto.CoverageRequest;
import com.ims.plan.dto.CoverageResponse;
import com.ims.plan.dto.EligibilityConfigRequest;
import com.ims.plan.dto.ExclusionRequest;
import com.ims.plan.dto.ExclusionResponse;
import com.ims.plan.dto.PlanApprovalRequest;
import com.ims.plan.dto.PlanAuditPageResponse;
import com.ims.plan.dto.PlanAuditResponse;
import com.ims.plan.dto.PlanPageResponse;
import com.ims.plan.dto.PlanRequest;
import com.ims.plan.dto.PlanResponse;
import com.ims.plan.dto.PlanUpdateRequest;
import com.ims.plan.dto.PremiumConfigRequest;
import com.ims.plan.entity.InsurancePlan;
import com.ims.plan.entity.PlanAuditLog;
import com.ims.plan.entity.PlanCoverage;
import com.ims.plan.entity.PlanExclusion;
import com.ims.plan.enums.PlanApprovalDecision;
import com.ims.plan.enums.PlanStatus;
import com.ims.plan.mapper.PlanMapper;
import com.ims.plan.repository.PlanCoverageRepository;
import com.ims.plan.repository.PlanExclusionRepository;
import com.ims.plan.repository.PlanRepository;
import com.ims.plan.service.PlanAuditService;
import com.ims.plan.service.PlanService;
import com.ims.plan.specification.PlanSpecification;
import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ProductStatus;
import com.ims.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlanServiceImpl implements PlanService {

    private final PlanRepository planRepository;
    private final ProductRepository productRepository;
    private final PlanMapper planMapper;
    private final PlanAuditService auditService;
    private final ResourceOwnershipGuard ownershipGuard;
    private final PlanCoverageRepository coverageRepository;
    private final PlanExclusionRepository exclusionRepository;

    @Override
    @Transactional
    public PlanResponse create(Long productId, PlanRequest request) {

        InsuranceProduct product = productRepository.findById(productId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Product not found with ID: " + productId
                )
            );

        ownershipGuard.assertProductAccess(product);

        if (product.getStatus() == ProductStatus.REJECTED
                || product.getStatus() == ProductStatus.INACTIVE) {
            throw new IllegalArgumentException(
                "Plan cannot be created under a rejected or inactive product"
            );
        }

        String code = normalizeCode(request.planCode());

        if (planRepository.existsByProduct_IdAndPlanCode(productId, code)) {
            throw new DuplicateResourceException(
                "Plan code already exists for this product: " + code
            );
        }

        InsurancePlan plan = new InsurancePlan();

        plan.setProduct(product);
        plan.setPlanCode(code);
        plan.setPlanName(request.planName().trim());
        plan.setDescription(
            request.description() == null
                ? null
                : request.description().trim()
        );
        plan.setStatus(PlanStatus.DRAFT);

        InsurancePlan saved = planRepository.save(plan);

        auditService.record(
            saved.getId(),
            "PLAN_CREATED",
            "Plan created",
            null,
            "planCode=" + code + "; status=DRAFT"
        );

        return planMapper.response(saved);
    }

    @Override
    public PlanPageResponse list(
            Long productId,
            int page,
            int size,
            String sortBy,
            String direction) {

        InsuranceProduct product = productRepository.findById(productId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Product not found with ID: " + productId
                )
            );

        ownershipGuard.assertProductAccess(product);

        Pageable pageable = createPageable(page, size, sortBy, direction);

        Page<InsurancePlan> result = planRepository.findAll(
            (root, query, cb) ->
                cb.equal(root.get("product").get("id"), productId),
            pageable
        );

        return toPageResponse(result);
    }

    @Override
    public PlanPageResponse search(
            Long productId,
            String planName,
            String planCode,
            String status,
            int page,
            int size,
            String sortBy,
            String direction) {

        if (productId != null) {
            InsuranceProduct product = productRepository.findById(productId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Product not found with ID: " + productId
                    )
                );

            ownershipGuard.assertProductAccess(product);
        }

        PlanStatus planStatus = null;

        if (status != null && !status.isBlank()) {
            try {
                planStatus = PlanStatus.valueOf(
                    status.trim().toUpperCase(Locale.ROOT)
                );
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(
                    "Invalid plan status: " + status
                );
            }
        }

        Pageable pageable = createPageable(page, size, sortBy, direction);

        Page<InsurancePlan> result = planRepository.findAll(
            PlanSpecification.filters(
                productId,
                planName,
                planCode,
                planStatus
            ),
            pageable
        );

        return toPageResponse(result);
    }

    @Override
    @Transactional
    public PlanResponse update(
            Long productId,
            Long planId,
            PlanUpdateRequest request) {

        InsurancePlan plan = planRepository
            .findByIdAndProduct_Id(planId, productId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Plan not found with ID: " + planId
                )
            );

        ownershipGuard.assertPlanAccess(plan);

        if (plan.getStatus() != PlanStatus.DRAFT
                && plan.getStatus() != PlanStatus.REJECTED) {
            throw new IllegalArgumentException(
                "Only DRAFT or REJECTED plans can be updated"
            );
        }

        String code = normalizeCode(request.planCode());

        boolean duplicate = planRepository
            .existsByProduct_IdAndPlanCodeAndIdNot(
                productId,
                code,
                planId
            );

        if (duplicate) {
            throw new DuplicateResourceException(
                "Plan code already exists for this product: " + code
            );
        }

        String oldValue =
            "planCode=" + plan.getPlanCode()
            + "; planName=" + plan.getPlanName();

        plan.setPlanCode(code);
        plan.setPlanName(request.planName().trim());
        plan.setDescription(
            request.description() == null
                ? null
                : request.description().trim()
        );

        InsurancePlan updated = planRepository.save(plan);

        auditService.record(
            updated.getId(),
            "PLAN_UPDATED",
            "Plan profile updated",
            oldValue,
            "planCode=" + code
                + "; planName=" + updated.getPlanName()
        );

        return planMapper.response(updated);
    }

    private String normalizeCode(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private Pageable createPageable(
            int page,
            int size,
            String sortBy,
            String direction) {

        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                "Page must be >= 0 and size must be between 1 and 100"
            );
        }

        List<String> allowedFields = List.of(
            "id",
            "planCode",
            "planName",
            "status",
            "createdAt",
            "basePremium"
        );

        if (sortBy == null || !allowedFields.contains(sortBy)) {
            throw new IllegalArgumentException(
                "Invalid plan sort field"
            );
        }

        if (direction == null
                || !(direction.equalsIgnoreCase("asc")
                || direction.equalsIgnoreCase("desc"))) {
            throw new IllegalArgumentException(
                "Direction must be asc or desc"
            );
        }

        Sort.Direction sortDirection =
            direction.equalsIgnoreCase("asc")
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        return PageRequest.of(
            page,
            size,
            Sort.by(sortDirection, sortBy)
        );
    }

    private PlanPageResponse toPageResponse(Page<InsurancePlan> page) {

        List<PlanResponse> content = page.getContent()
            .stream()
            .map(planMapper::response)
            .toList();

        return new PlanPageResponse(
            content,
            page.getNumber(),
            page.getSize(),
            page.getTotalElements(),
            page.getTotalPages(),
            page.isLast()
        );
    }
    

	private InsurancePlan getAccessiblePlan(Long planId) {
	
	    InsurancePlan plan = planRepository.findById(planId)
	        .orElseThrow(() ->
	            new ResourceNotFoundException(
	                "Plan not found with ID: " + planId
	            )
	        );
	
	    ownershipGuard.assertPlanAccess(plan);
	
	    return plan;
	}
	
	private void validatePlanEditable(InsurancePlan plan) {
	
	    if (plan.getStatus() != PlanStatus.DRAFT
	            && plan.getStatus() != PlanStatus.REJECTED) {
	
	        throw new IllegalArgumentException(
	            "Only DRAFT or REJECTED plans can be configured"
	        );
	    }
	}
	
	private PlanCoverage getAccessibleCoverage(
	        Long planId,
	        Long coverageId) {
	
	    PlanCoverage coverage = coverageRepository
	        .findByIdAndPlan_Id(coverageId, planId)
	        .orElseThrow(() ->
	            new ResourceNotFoundException(
	                "Coverage not found with ID: " + coverageId
	            )
	        );
	
	    ownershipGuard.assertPlanAccess(coverage.getPlan());
	
	    return coverage;
	}
	
	private CoverageResponse toCoverageResponse(PlanCoverage coverage) {
	
	    return new CoverageResponse(
	        coverage.getId(),
	        coverage.getPlan().getId(),
	        coverage.getCoverageCode(),
	        coverage.getCoverageName(),
	        coverage.getDescription(),
	        coverage.getCoverageLimit(),
	        coverage.getDeductibleAmount(),
	        coverage.getCreatedAt(),
	        coverage.getUpdatedAt()
	    );
	}
	
	private ExclusionResponse toExclusionResponse(PlanExclusion exclusion) {
	
	    return new ExclusionResponse(
	        exclusion.getId(),
	        exclusion.getCoverage().getId(),
	        exclusion.getExclusionCode(),
	        exclusion.getExclusionName(),
	        exclusion.getDescription(),
	        exclusion.getCreatedAt(),
	        exclusion.getUpdatedAt()
	    );
	}
	
	private String normalizeCodeValue(String value) {
	    return value.trim().toUpperCase(Locale.ROOT);
	}


    // =========================================================
    // IMS-313: COVERAGE MANAGEMENT
    // =========================================================

    @Override
    @Transactional
    public CoverageResponse createCoverage(
            Long planId,
            CoverageRequest request) {

        InsurancePlan plan = getAccessiblePlan(planId);
        validatePlanEditable(plan);

        String code = normalizeCodeValue(request.coverageCode());

        if (coverageRepository.existsByPlan_IdAndCoverageCode(planId, code)) {
            throw new DuplicateResourceException(
                "Coverage code already exists: " + code
            );
        }

        validateDeductible(
            request.coverageLimit(),
            request.deductibleAmount()
        );

        PlanCoverage coverage = new PlanCoverage();
        coverage.setPlan(plan);
        coverage.setCoverageCode(code);
        coverage.setCoverageName(request.coverageName().trim());
        coverage.setDescription(
            request.description() == null
                ? null
                : request.description().trim()
        );
        coverage.setCoverageLimit(request.coverageLimit());
        coverage.setDeductibleAmount(request.deductibleAmount());

        PlanCoverage saved = coverageRepository.save(coverage);

        auditService.record(
            planId,
            "COVERAGE_CREATED",
            "Plan coverage created",
            null,
            "coverageCode=" + code
                + "; coverageLimit=" + saved.getCoverageLimit()
                + "; deductible=" + saved.getDeductibleAmount()
        );

        return toCoverageResponse(saved);
    }

    @Override
    public List<CoverageResponse> listCoverages(Long planId) {

        InsurancePlan plan = getAccessiblePlan(planId);

        return coverageRepository.findAllByPlan_Id(plan.getId())
            .stream()
            .map(this::toCoverageResponse)
            .toList();
    }

    @Override
    @Transactional
    public CoverageResponse updateCoverage(
            Long planId,
            Long coverageId,
            CoverageRequest request) {

        InsurancePlan plan = getAccessiblePlan(planId);
        validatePlanEditable(plan);

        PlanCoverage coverage =
            getAccessibleCoverage(planId, coverageId);

        String code = normalizeCodeValue(request.coverageCode());

        boolean duplicate = coverageRepository
            .existsByPlan_IdAndCoverageCodeAndIdNot(
                planId,
                code,
                coverageId
            );

        if (duplicate) {
            throw new DuplicateResourceException(
                "Coverage code already exists: " + code
            );
        }

        validateDeductible(
            request.coverageLimit(),
            request.deductibleAmount()
        );

        String oldValue =
            "coverageCode=" + coverage.getCoverageCode()
            + "; coverageLimit=" + coverage.getCoverageLimit()
            + "; deductible=" + coverage.getDeductibleAmount();

        coverage.setCoverageCode(code);
        coverage.setCoverageName(request.coverageName().trim());
        coverage.setDescription(
            request.description() == null
                ? null
                : request.description().trim()
        );
        coverage.setCoverageLimit(request.coverageLimit());
        coverage.setDeductibleAmount(request.deductibleAmount());

        PlanCoverage updated = coverageRepository.save(coverage);

        auditService.record(
            planId,
            "COVERAGE_UPDATED",
            "Plan coverage updated",
            oldValue,
            "coverageCode=" + code
                + "; coverageLimit=" + updated.getCoverageLimit()
                + "; deductible=" + updated.getDeductibleAmount()
        );

        return toCoverageResponse(updated);
    }

    @Override
    @Transactional
    public void deleteCoverage(Long planId, Long coverageId) {

        InsurancePlan plan = getAccessiblePlan(planId);
        validatePlanEditable(plan);

        PlanCoverage coverage =
            getAccessibleCoverage(planId, coverageId);

        String oldValue =
            "coverageCode=" + coverage.getCoverageCode();

        // Delete child exclusions first to satisfy the foreign key.
        List<PlanExclusion> exclusions =
            exclusionRepository.findAllByCoverage_Id(coverageId);

        if (!exclusions.isEmpty()) {
            exclusionRepository.deleteAll(exclusions);
        }

        coverageRepository.delete(coverage);

        auditService.record(
            planId,
            "COVERAGE_DELETED",
            "Plan coverage deleted",
            oldValue,
            null
        );
    }


    // =========================================================
    // IMS-313: EXCLUSION MANAGEMENT
    // =========================================================

    @Override
    @Transactional
    public ExclusionResponse createExclusion(
            Long planId,
            Long coverageId,
            ExclusionRequest request) {

        InsurancePlan plan = getAccessiblePlan(planId);
        validatePlanEditable(plan);

        PlanCoverage coverage =
            getAccessibleCoverage(planId, coverageId);

        String code = normalizeCodeValue(request.exclusionCode());

        if (exclusionRepository
                .existsByCoverage_IdAndExclusionCode(coverageId, code)) {

            throw new DuplicateResourceException(
                "Exclusion code already exists: " + code
            );
        }

        PlanExclusion exclusion = new PlanExclusion();
        exclusion.setCoverage(coverage);
        exclusion.setExclusionCode(code);
        exclusion.setExclusionName(request.exclusionName().trim());
        exclusion.setDescription(
            request.description() == null
                ? null
                : request.description().trim()
        );

        PlanExclusion saved = exclusionRepository.save(exclusion);

        auditService.record(
            planId,
            "EXCLUSION_CREATED",
            "Coverage exclusion created",
            null,
            "coverageId=" + coverageId
                + "; exclusionCode=" + code
        );

        return toExclusionResponse(saved);
    }

    @Override
    public List<ExclusionResponse> listExclusions(
            Long planId,
            Long coverageId) {

        getAccessiblePlan(planId);

        // Also verifies that this coverage belongs to the requested plan.
        getAccessibleCoverage(planId, coverageId);

        return exclusionRepository.findAllByCoverage_Id(coverageId)
            .stream()
            .map(this::toExclusionResponse)
            .toList();
    }

    @Override
    @Transactional
    public ExclusionResponse updateExclusion(
            Long planId,
            Long coverageId,
            Long exclusionId,
            ExclusionRequest request) {

        InsurancePlan plan = getAccessiblePlan(planId);
        validatePlanEditable(plan);

        getAccessibleCoverage(planId, coverageId);

        PlanExclusion exclusion = exclusionRepository
            .findByIdAndCoverage_Id(exclusionId, coverageId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Exclusion not found with ID: " + exclusionId
                )
            );

        String code = normalizeCodeValue(request.exclusionCode());

        boolean duplicate = exclusionRepository
            .existsByCoverage_IdAndExclusionCodeAndIdNot(
                coverageId,
                code,
                exclusionId
            );

        if (duplicate) {
            throw new DuplicateResourceException(
                "Exclusion code already exists: " + code
            );
        }

        String oldValue =
            "exclusionCode=" + exclusion.getExclusionCode()
            + "; exclusionName=" + exclusion.getExclusionName();

        exclusion.setExclusionCode(code);
        exclusion.setExclusionName(request.exclusionName().trim());
        exclusion.setDescription(
            request.description() == null
                ? null
                : request.description().trim()
        );

        PlanExclusion updated = exclusionRepository.save(exclusion);

        auditService.record(
            planId,
            "EXCLUSION_UPDATED",
            "Coverage exclusion updated",
            oldValue,
            "exclusionCode=" + code
                + "; exclusionName=" + updated.getExclusionName()
        );

        return toExclusionResponse(updated);
    }

    @Override
    @Transactional
    public void deleteExclusion(
            Long planId,
            Long coverageId,
            Long exclusionId) {

        InsurancePlan plan = getAccessiblePlan(planId);
        validatePlanEditable(plan);

        getAccessibleCoverage(planId, coverageId);

        PlanExclusion exclusion = exclusionRepository
            .findByIdAndCoverage_Id(exclusionId, coverageId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Exclusion not found with ID: " + exclusionId
                )
            );

        String oldValue =
            "exclusionCode=" + exclusion.getExclusionCode();

        exclusionRepository.delete(exclusion);

        auditService.record(
            planId,
            "EXCLUSION_DELETED",
            "Coverage exclusion deleted",
            oldValue,
            null
        );
    }


    // =========================================================
    // IMS-314: PREMIUM CONFIGURATION
    // =========================================================

    @Override
    @Transactional
    public PlanResponse configurePremium(
            Long planId,
            PremiumConfigRequest request) {

        InsurancePlan plan = getAccessiblePlan(planId);
        validatePlanEditable(plan);

        String oldValue =
            "basePremium=" + plan.getBasePremium()
            + "; premiumFrequency=" + plan.getPremiumFrequency();

        plan.setBasePremium(request.basePremium());
        plan.setPremiumFrequency(request.premiumFrequency());

        InsurancePlan updated = planRepository.save(plan);

        auditService.record(
            planId,
            "PREMIUM_CONFIGURED",
            "Plan premium configuration updated",
            oldValue,
            "basePremium=" + updated.getBasePremium()
                + "; premiumFrequency=" + updated.getPremiumFrequency()
        );

        return planMapper.response(updated);
    }


    // =========================================================
    // IMS-315: ELIGIBILITY CONFIGURATION
    // =========================================================

    @Override
    @Transactional
    public PlanResponse configureEligibility(
            Long planId,
            EligibilityConfigRequest request) {

        InsurancePlan plan = getAccessiblePlan(planId);
        validatePlanEditable(plan);

        if (request.minEntryAge() > request.maxEntryAge()) {
            throw new IllegalArgumentException(
                "Minimum entry age cannot be greater than maximum entry age"
            );
        }

        if (request.minSumInsured().compareTo(
                request.maxSumInsured()) > 0) {

            throw new IllegalArgumentException(
                "Minimum sum insured cannot be greater than maximum sum insured"
            );
        }

        String oldValue =
            "minEntryAge=" + plan.getMinEntryAge()
            + "; maxEntryAge=" + plan.getMaxEntryAge()
            + "; minSumInsured=" + plan.getMinSumInsured()
            + "; maxSumInsured=" + plan.getMaxSumInsured();

        plan.setMinEntryAge(request.minEntryAge());
        plan.setMaxEntryAge(request.maxEntryAge());
        plan.setMinSumInsured(request.minSumInsured());
        plan.setMaxSumInsured(request.maxSumInsured());
        plan.setEligibilityCriteria(
            request.eligibilityCriteria() == null
                ? null
                : request.eligibilityCriteria().trim()
        );

        InsurancePlan updated = planRepository.save(plan);

        auditService.record(
            planId,
            "ELIGIBILITY_CONFIGURED",
            "Plan eligibility configuration updated",
            oldValue,
            "minEntryAge=" + updated.getMinEntryAge()
                + "; maxEntryAge=" + updated.getMaxEntryAge()
                + "; minSumInsured=" + updated.getMinSumInsured()
                + "; maxSumInsured=" + updated.getMaxSumInsured()
        );

        return planMapper.response(updated);
    }


    // =========================================================
    // COMMON VALIDATION
    // =========================================================

    private void validateDeductible(
            BigDecimal coverageLimit,
            BigDecimal deductibleAmount) {

        if (coverageLimit == null || coverageLimit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                "Coverage limit must be greater than zero"
            );
        }

        if (deductibleAmount == null
                || deductibleAmount.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                "Deductible amount cannot be negative"
            );
        }

        if (deductibleAmount.compareTo(coverageLimit) > 0) {
            throw new IllegalArgumentException(
                "Deductible amount cannot exceed coverage limit"
            );
        }
    }
    

    // =========================================================
    // IMS-316: PLAN SUBMISSION FOR APPROVAL
    // =========================================================

    @Override
    @Transactional
    public PlanResponse submitForApproval(Long planId) {

        InsurancePlan plan = getAccessiblePlan(planId);

        if (plan.getStatus() != PlanStatus.DRAFT
                && plan.getStatus() != PlanStatus.REJECTED) {

            throw new IllegalArgumentException(
                "Only DRAFT or REJECTED plans can be submitted for approval"
            );
        }

        String oldValue = "status=" + plan.getStatus();

        plan.setStatus(PlanStatus.PENDING_APPROVAL);
        plan.setSubmittedAt(Instant.now());

        // Clear the previous rejection decision when resubmitting.
        plan.setDecisionAt(null);
        plan.setDecisionRemarks(null);

        InsurancePlan saved = planRepository.save(plan);

        auditService.record(
            planId,
            "PLAN_SUBMITTED",
            "Plan submitted for approval",
            oldValue,
            "status=" + saved.getStatus()
        );

        return planMapper.response(saved);
    }


    // =========================================================
    // IMS-316: APPROVE / REJECT
    // =========================================================

    @Override
    @Transactional
    public PlanResponse decideApproval(
            Long planId,
            PlanApprovalRequest request) {

        InsurancePlan plan = getAccessiblePlan(planId);

        if (plan.getStatus() != PlanStatus.PENDING_APPROVAL) {

            throw new IllegalArgumentException(
                "Only PENDING_APPROVAL plans can receive an approval decision"
            );
        }

        String oldValue = "status=" + plan.getStatus();

        PlanStatus newStatus;

        if (request.decision() == PlanApprovalDecision.APPROVE) {
            newStatus = PlanStatus.APPROVED;
        } else if (request.decision() == PlanApprovalDecision.REJECT) {
            newStatus = PlanStatus.REJECTED;
        } else {
            throw new IllegalArgumentException(
                "Unsupported plan approval decision"
            );
        }

        plan.setStatus(newStatus);
        plan.setDecisionAt(Instant.now());
        plan.setDecisionRemarks(request.remarks().trim());

        InsurancePlan saved = planRepository.save(plan);

        String action = request.decision() == PlanApprovalDecision.APPROVE
            ? "PLAN_APPROVED"
            : "PLAN_REJECTED";

        auditService.record(
            planId,
            action,
            "Plan approval decision: " + request.decision(),
            oldValue,
            "status=" + saved.getStatus()
                + "; remarks=" + saved.getDecisionRemarks()
        );

        return planMapper.response(saved);
    }


    // =========================================================
    // IMS-316: APPROVAL QUEUE
    // =========================================================

    @Override
    public PlanPageResponse approvalQueue(
            int page,
            int size,
            String sortBy,
            String direction) {

        Pageable pageable = createPageable(
            page,
            size,
            sortBy,
            direction
        );

        Page<InsurancePlan> result =
            planRepository.findAllByStatus(
                PlanStatus.PENDING_APPROVAL,
                pageable
            );

        return toPageResponse(result);
    }


    // =========================================================
    // IMS-317: PLAN ACTIVATION
    // =========================================================

    @Override
    @Transactional
    public PlanResponse activate(Long planId) {

        InsurancePlan plan = getAccessiblePlan(planId);

        if (plan.getStatus() != PlanStatus.APPROVED) {

            throw new IllegalArgumentException(
                "Only APPROVED plans can be activated"
            );
        }

        if (plan.getProduct().getStatus() != ProductStatus.ACTIVE) {

            throw new IllegalArgumentException(
                "Plan cannot be activated because its product is not ACTIVE"
            );
        }

        String oldValue = "status=" + plan.getStatus();

        plan.setStatus(PlanStatus.ACTIVE);
        plan.setActivatedAt(Instant.now());

        InsurancePlan saved = planRepository.save(plan);

        auditService.record(
            planId,
            "PLAN_ACTIVATED",
            "Plan activated successfully",
            oldValue,
            "status=" + saved.getStatus()
                + "; activatedAt=" + saved.getActivatedAt()
        );

        return planMapper.response(saved);
    }


    // =========================================================
    // IMS-317: PLAN DEACTIVATION
    // =========================================================

    @Override
    @Transactional
    public PlanResponse deactivate(Long planId) {

        InsurancePlan plan = getAccessiblePlan(planId);

        if (plan.getStatus() != PlanStatus.ACTIVE) {

            throw new IllegalArgumentException(
                "Only ACTIVE plans can be deactivated"
            );
        }

        String oldValue = "status=" + plan.getStatus();

        plan.setStatus(PlanStatus.INACTIVE);

        InsurancePlan saved = planRepository.save(plan);

        auditService.record(
            planId,
            "PLAN_DEACTIVATED",
            "Plan deactivated successfully",
            oldValue,
            "status=" + saved.getStatus()
        );

        return planMapper.response(saved);
    }


    // =========================================================
    // IMS-318: PLAN AUDIT HISTORY
    // =========================================================

    @Override
    public PlanAuditPageResponse auditHistory(
            Long planId,
            String action,
            int page,
            int size) {

        // Check that the plan exists and the current user can access it.
        getAccessiblePlan(planId);

        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                "Page must be >= 0 and size must be between 1 and 100"
            );
        }

        Pageable pageable = PageRequest.of(
            page,
            size,
            Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<PlanAuditLog> auditPage =
            auditService.history(planId, action, pageable);

        List<PlanAuditResponse> content =
            auditPage.getContent()
                .stream()
                .map(audit -> new PlanAuditResponse(
                    audit.getId(),
                    audit.getPlanId(),
                    audit.getAction(),
                    audit.getDescription(),
                    audit.getOldValue(),
                    audit.getNewValue(),
                    audit.getPerformedBy(),
                    audit.getCreatedAt()
                ))
                .toList();

        return new PlanAuditPageResponse(
            content,
            auditPage.getNumber(),
            auditPage.getSize(),
            auditPage.getTotalElements(),
            auditPage.getTotalPages(),
            auditPage.isLast()
        );
    }

    
}