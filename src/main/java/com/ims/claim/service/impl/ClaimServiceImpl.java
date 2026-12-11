
package com.ims.claim.service.impl;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ims.claim.dto.ClaimCreateRequest;
import com.ims.claim.dto.ClaimDecisionRequest;
import com.ims.claim.dto.ClaimResponse;
import com.ims.claim.dto.ClaimSettlementRequest;
import com.ims.claim.entity.Claim;
import com.ims.claim.enums.ClaimStatus;
import com.ims.claim.repository.ClaimRepository;
import com.ims.claim.service.ClaimService;
import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.notification.service.NotificationService;
import com.ims.policy.entity.Policy;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.repository.PolicyRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClaimServiceImpl implements ClaimService {

    private final ClaimRepository claimRepository;
    private final PolicyRepository policyRepository;
    private final ResourceOwnershipGuard ownershipGuard;
    private final Clock renewalClock;
    private final NotificationService notificationService;

    // Register a claim against a valid insurance policy.
    @Override
    @Transactional
    public ClaimResponse create(ClaimCreateRequest request) {

        Policy policy = getAccessiblePolicy(request.policyId());

        if (policy.getStatus() != PolicyStatus.ACTIVE
                && policy.getStatus() != PolicyStatus.EXPIRED) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Claims are not allowed for this policy status"
            );
        }

        LocalDate today = LocalDate.now(renewalClock);

        if (request.incidentDate().isAfter(today)) {
            throw new IllegalArgumentException(
                "Incident date cannot be in the future"
            );
        }

        if (request.incidentDate().isBefore(policy.getPolicyStartDate())
                || request.incidentDate().isAfter(
                    policy.getPolicyEndDate()
                )) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Incident date must fall within the policy coverage period"
            );
        }

        if (request.claimedAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                "Claimed amount must be greater than zero"
            );
        }

        Claim claim = new Claim();

        claim.setClaimNumber(generateClaimNumber());
        claim.setPolicy(policy);
        claim.setInsurerId(policy.getInsurerId());
        claim.setClaimType(request.claimType().trim());
        claim.setDescription(request.description().trim());
        claim.setIncidentDate(request.incidentDate());
        claim.setClaimedAmount(request.claimedAmount());
        claim.setStatus(ClaimStatus.SUBMITTED);

        Claim saved = claimRepository.save(claim);

        notificationService.notifyClaimSubmitted(saved);

        return toResponse(saved);
    }

    // Fetch claim details after ownership verification.
    @Override
    public ClaimResponse getById(Long claimId) {

        return toResponse(getAccessibleClaim(claimId));
    }

    // Search claims within the current insurer's scope.
    @Override
    public Page<ClaimResponse> search(
            ClaimStatus status,
            Pageable pageable) {

        Page<Claim> claims;

        if (ownershipGuard.isSuperAdmin()) {

            claims = status == null
                ? claimRepository.findAll(pageable)
                : claimRepository.findAllByStatus(status, pageable);

        } else {

            Long insurerId = ownershipGuard.currentInsurerId();

            claims = status == null
                ? claimRepository.findAllByInsurerId(
                    insurerId, pageable
                )
                : claimRepository.findAllByInsurerIdAndStatus(
                    insurerId, status, pageable
                );
        }

        return claims.map(this::toResponse);
    }

    // Fetch claims belonging to a particular policy.
    @Override
    public List<ClaimResponse> getPolicyClaims(Long policyId) {

        getAccessiblePolicy(policyId);

        return claimRepository
            .findAllByPolicy_IdOrderByCreatedAtDesc(policyId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    // Move a submitted claim into the review stage.
    @Override
    @Transactional
    public ClaimResponse startReview(Long claimId) {

        Claim claim = getAccessibleClaim(claimId);

        if (claim.getStatus() != ClaimStatus.SUBMITTED) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only submitted claims can enter review"
            );
        }

        claim.setStatus(ClaimStatus.UNDER_REVIEW);
        claim.setReviewStartedAt(Instant.now(renewalClock));
        claim.setReviewedBy(ownershipGuard.currentUserId());

        return toResponse(claimRepository.save(claim));
    }

    // Approve or reject a claim after review.
    @Override
    @Transactional
    public ClaimResponse decide(
            Long claimId,
            ClaimDecisionRequest request) {

        Claim claim = getAccessibleClaim(claimId);

        if (claim.getStatus() != ClaimStatus.UNDER_REVIEW) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only claims under review can be decided"
            );
        }

        if (request.decision() != ClaimStatus.APPROVED
                && request.decision() != ClaimStatus.REJECTED) {

            throw new IllegalArgumentException(
                "Decision must be APPROVED or REJECTED"
            );
        }

        if (request.decision() == ClaimStatus.APPROVED) {

            BigDecimal approved = request.approvedAmount();

            if (approved == null
                    || approved.compareTo(BigDecimal.ZERO) <= 0) {

                throw new IllegalArgumentException(
                    "Approved amount must be greater than zero"
                );
            }

            if (approved.compareTo(claim.getClaimedAmount()) > 0) {
                throw new IllegalArgumentException(
                    "Approved amount cannot exceed claimed amount"
                );
            }

            if (approved.compareTo(
                    claim.getPolicy().getSumInsured()) > 0) {

                throw new IllegalArgumentException(
                    "Approved amount cannot exceed sum insured"
                );
            }

            claim.setApprovedAmount(approved);

        } else {

            if (request.remarks() == null
                    || request.remarks().isBlank()) {

                throw new IllegalArgumentException(
                    "Rejection remarks are required"
                );
            }

            claim.setApprovedAmount(null);
        }

        claim.setStatus(request.decision());
        claim.setReviewRemarks(
            request.remarks() == null
                ? null
                : request.remarks().trim()
        );
        claim.setDecisionAt(Instant.now(renewalClock));
        claim.setReviewedBy(ownershipGuard.currentUserId());

        Claim saved = claimRepository.save(claim);

        notificationService.notifyClaimDecision(saved);

        return toResponse(saved);
    }

    // Record settlement for an approved claim.
    @Override
    @Transactional
    public ClaimResponse settle(
            Long claimId,
            ClaimSettlementRequest request) {

        Claim claim = getAccessibleClaim(claimId);

        if (claim.getStatus() != ClaimStatus.APPROVED) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only approved claims can be settled"
            );
        }

        claim.setStatus(ClaimStatus.SETTLED);
        claim.setSettlementReference(
            request.settlementReference().trim()
        );
        claim.setSettledAt(Instant.now(renewalClock));
        claim.setSettledBy(ownershipGuard.currentUserId());

        Claim saved = claimRepository.save(claim);

        notificationService.notifyClaimSettled(saved);

        return toResponse(saved);
    }

    // Verify policy ownership before allowing operations.
    private Policy getAccessiblePolicy(Long policyId) {

        Policy policy = policyRepository.findById(policyId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Policy not found: " + policyId
                )
            );

        if (!ownershipGuard.isSuperAdmin()
                && !policy.getInsurerId().equals(
                    ownershipGuard.currentInsurerId()
                )) {

            throw new AccessDeniedException(
                "You are not authorized to access this policy"
            );
        }

        return policy;
    }

    // Verify claim ownership before allowing operations.
    private Claim getAccessibleClaim(Long claimId) {

        Claim claim = claimRepository.findById(claimId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Claim not found: " + claimId
                )
            );

        if (!ownershipGuard.isSuperAdmin()
                && !claim.getInsurerId().equals(
                    ownershipGuard.currentInsurerId()
                )) {

            throw new AccessDeniedException(
                "You are not authorized to access this claim"
            );
        }

        return claim;
    }

    private String generateClaimNumber() {

        return "CLM-" + UUID.randomUUID()
            .toString()
            .replace("-", "")
            .substring(0, 12)
            .toUpperCase();
    }

    private ClaimResponse toResponse(Claim claim) {

        return new ClaimResponse(
            claim.getId(),
            claim.getClaimNumber(),

            claim.getPolicy().getId(),
            claim.getPolicy().getPolicyNumber(),
            claim.getPolicy().getCustomer().getId(),
            claim.getInsurerId(),

            claim.getClaimType(),
            claim.getDescription(),
            claim.getIncidentDate(),

            claim.getClaimedAmount(),
            claim.getApprovedAmount(),

            claim.getStatus(),

            claim.getReviewedBy(),
            claim.getReviewRemarks(),
            claim.getReviewStartedAt(),
            claim.getDecisionAt(),

            claim.getSettlementReference(),
            claim.getSettledAt(),
            claim.getSettledBy(),

            claim.getCreatedAt()
        );
    }
}
