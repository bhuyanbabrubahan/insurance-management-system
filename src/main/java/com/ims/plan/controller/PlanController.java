package com.ims.plan.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ims.common.response.ApiResponse;
import com.ims.plan.dto.CoverageRequest;
import com.ims.plan.dto.CoverageResponse;
import com.ims.plan.dto.EligibilityConfigRequest;
import com.ims.plan.dto.ExclusionRequest;
import com.ims.plan.dto.ExclusionResponse;
import com.ims.plan.dto.PlanApprovalRequest;
import com.ims.plan.dto.PlanAuditPageResponse;
import com.ims.plan.dto.PlanPageResponse;
import com.ims.plan.dto.PlanRequest;
import com.ims.plan.dto.PlanResponse;
import com.ims.plan.dto.PlanUpdateRequest;
import com.ims.plan.dto.PremiumConfigRequest;
import com.ims.plan.service.PlanService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class PlanController {

    private final PlanService planService;

    // IMS-309: Create plan
    @PostMapping("/api/v1/products/{productId}/plans")
    public ResponseEntity<ApiResponse<PlanResponse>> create(
            @PathVariable Long productId,
            @Valid @RequestBody PlanRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse.success(
                "Insurance plan created successfully",
                planService.create(productId, request)
            )
        );
    }

    // IMS-310: Product-wise plan listing
    @GetMapping("/api/v1/products/{productId}/plans")
    public ResponseEntity<ApiResponse<PlanPageResponse>> list(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "planName") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Product plans retrieved successfully",
                planService.list(
                    productId, page, size, sortBy, direction
                )
            )
        );
    }

    // IMS-312: Update DRAFT/REJECTED plan
    @PutMapping("/api/v1/products/{productId}/plans/{planId}")
    public ResponseEntity<ApiResponse<PlanResponse>> update(
            @PathVariable Long productId,
            @PathVariable Long planId,
            @Valid @RequestBody PlanUpdateRequest request) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Plan profile updated successfully",
                planService.update(productId, planId, request)
            )
        );
    }

    // IMS-311: Cross-product search
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @GetMapping("/api/v1/plans")
    public ResponseEntity<ApiResponse<PlanPageResponse>> search(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String planName,
            @RequestParam(required = false) String planCode,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "planName") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Plans searched successfully",
                planService.search(
                    productId,
                    planName,
                    planCode,
                    status,
                    page,
                    size,
                    sortBy,
                    direction
                )
            )
        );
    }
    

    // =========================================================
    // IMS-313: COVERAGE MANAGEMENT
    // =========================================================

    @PostMapping("/api/v1/plans/{planId}/coverages")
    public ResponseEntity<ApiResponse<CoverageResponse>> createCoverage(
            @PathVariable Long planId,
            @Valid @RequestBody CoverageRequest request) {

        CoverageResponse response =
            planService.createCoverage(planId, request);

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(
                "Coverage created successfully",
                response
            ));
    }

    @GetMapping("/api/v1/plans/{planId}/coverages")
    public ResponseEntity<ApiResponse<List<CoverageResponse>>> listCoverages(
            @PathVariable Long planId) {

        List<CoverageResponse> response =
            planService.listCoverages(planId);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Coverages fetched successfully",
                response
            )
        );
    }

    @PutMapping("/api/v1/plans/{planId}/coverages/{coverageId}")
    public ResponseEntity<ApiResponse<CoverageResponse>> updateCoverage(
            @PathVariable Long planId,
            @PathVariable Long coverageId,
            @Valid @RequestBody CoverageRequest request) {

        CoverageResponse response =
            planService.updateCoverage(planId, coverageId, request);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Coverage updated successfully",
                response
            )
        );
    }

    @DeleteMapping("/api/v1/plans/{planId}/coverages/{coverageId}")
    public ResponseEntity<ApiResponse<Void>> deleteCoverage(
            @PathVariable Long planId,
            @PathVariable Long coverageId) {

        planService.deleteCoverage(planId, coverageId);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Coverage deleted successfully",
                null
            )
        );
    }


    // =========================================================
    // IMS-313: EXCLUSION MANAGEMENT
    // =========================================================

	@PostMapping("/api/v1/plans/{planId}/coverages/{coverageId}/exclusions")
    public ResponseEntity<ApiResponse<ExclusionResponse>> createExclusion(
            @PathVariable Long planId,
            @PathVariable Long coverageId,
            @Valid @RequestBody ExclusionRequest request) {

        ExclusionResponse response =
            planService.createExclusion(planId, coverageId, request);

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(
                "Exclusion created successfully",
                response
            ));
    }

	@GetMapping("/api/v1/plans/{planId}/coverages/{coverageId}/exclusions")
    public ResponseEntity<ApiResponse<List<ExclusionResponse>>> listExclusions(
            @PathVariable Long planId,
            @PathVariable Long coverageId) {

        List<ExclusionResponse> response =
            planService.listExclusions(planId, coverageId);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Exclusions fetched successfully",
                response
            )
        );
    }

	@PutMapping(
		    "/api/v1/plans/{planId}/coverages/{coverageId}/exclusions/{exclusionId}"
		)
    public ResponseEntity<ApiResponse<ExclusionResponse>> updateExclusion(
            @PathVariable Long planId,
            @PathVariable Long coverageId,
            @PathVariable Long exclusionId,
            @Valid @RequestBody ExclusionRequest request) {

        ExclusionResponse response =
            planService.updateExclusion(
                planId,
                coverageId,
                exclusionId,
                request
            );

        return ResponseEntity.ok(
            ApiResponse.success(
                "Exclusion updated successfully",
                response
            )
        );
    }

	@DeleteMapping(
		    "/api/v1/plans/{planId}/coverages/{coverageId}/exclusions/{exclusionId}"
		)
    public ResponseEntity<ApiResponse<Void>> deleteExclusion(
            @PathVariable Long planId,
            @PathVariable Long coverageId,
            @PathVariable Long exclusionId) {

        planService.deleteExclusion(
            planId,
            coverageId,
            exclusionId
        );

        return ResponseEntity.ok(
            ApiResponse.success(
                "Exclusion deleted successfully",
                null
            )
        );
    }


    // =========================================================
    // IMS-314: PREMIUM CONFIGURATION
    // =========================================================

	@PutMapping("/api/v1/plans/{planId}/premium")
    public ResponseEntity<ApiResponse<PlanResponse>> configurePremium(
            @PathVariable Long planId,
            @Valid @RequestBody PremiumConfigRequest request) {

        PlanResponse response =
            planService.configurePremium(planId, request);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Premium configuration updated successfully",
                response
            )
        );
    }


    // =========================================================
    // IMS-315: ELIGIBILITY CONFIGURATION
    // =========================================================

	@PutMapping("/api/v1/plans/{planId}/eligibility")
    public ResponseEntity<ApiResponse<PlanResponse>> configureEligibility(
            @PathVariable Long planId,
            @Valid @RequestBody EligibilityConfigRequest request) {

        PlanResponse response =
            planService.configureEligibility(planId, request);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Eligibility configuration updated successfully",
                response
            )
        );
    }
	
	

    // =========================================================
    // IMS-316: SUBMIT PLAN FOR APPROVAL
    // =========================================================

    @PostMapping("/api/v1/plans/{planId}/submit")
    public ResponseEntity<ApiResponse<PlanResponse>> submitForApproval(
            @PathVariable Long planId) {

        PlanResponse response =
            planService.submitForApproval(planId);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Plan submitted for approval successfully",
                response
            )
        );
    }


    // =========================================================
    // IMS-316: APPROVAL QUEUE
    // =========================================================

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @GetMapping("/api/v1/plans/approval-queue")
    public ResponseEntity<ApiResponse<PlanPageResponse>> approvalQueue(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        PlanPageResponse response = planService.approvalQueue(
            page,
            size,
            sortBy,
            direction
        );

        return ResponseEntity.ok(
            ApiResponse.success(
                "Plan approval queue fetched successfully",
                response
            )
        );
    }


    // =========================================================
    // IMS-316: APPROVE / REJECT PLAN
    // =========================================================

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PostMapping("/api/v1/plans/{planId}/approval-decision")
    public ResponseEntity<ApiResponse<PlanResponse>> decideApproval(
            @PathVariable Long planId,
            @Valid @RequestBody PlanApprovalRequest request) {

        PlanResponse response =
            planService.decideApproval(planId, request);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Plan approval decision recorded successfully",
                response
            )
        );
    }


    // =========================================================
    // IMS-317: ACTIVATE PLAN
    // =========================================================

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PostMapping("/api/v1/plans/{planId}/activate")
    public ResponseEntity<ApiResponse<PlanResponse>> activate(
            @PathVariable Long planId) {

        PlanResponse response = planService.activate(planId);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Plan activated successfully",
                response
            )
        );
    }


    // =========================================================
    // IMS-317: DEACTIVATE PLAN
    // =========================================================

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PostMapping("/api/v1/plans/{planId}/deactivate")
    public ResponseEntity<ApiResponse<PlanResponse>> deactivate(
            @PathVariable Long planId) {

        PlanResponse response = planService.deactivate(planId);

        return ResponseEntity.ok(
            ApiResponse.success(
                "Plan deactivated successfully",
                response
            )
        );
    }


    // =========================================================
    // IMS-318: PLAN AUDIT HISTORY
    // =========================================================

    @GetMapping("/api/v1/plans/{planId}/audit-logs")
    public ResponseEntity<ApiResponse<PlanAuditPageResponse>> auditHistory(
            @PathVariable Long planId,
            @RequestParam(required = false) String action,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        PlanAuditPageResponse response =
            planService.auditHistory(
                planId,
                action,
                page,
                size
            );

        return ResponseEntity.ok(
            ApiResponse.success(
                "Plan audit history fetched successfully",
                response
            )
        );
    }


}