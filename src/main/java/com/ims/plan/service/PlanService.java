
package com.ims.plan.service;

import java.util.List;

import com.ims.plan.dto.*;

public interface PlanService {

	PlanResponse create(Long productId, PlanRequest request);

	PlanPageResponse list(Long productId, int page, int size, String sortBy, String direction);

	PlanPageResponse search(Long productId, String planName, String planCode, String status, int page, int size,
			String sortBy, String direction);

	PlanResponse update(Long productId, Long planId, PlanUpdateRequest request);

	// IMS-313: Coverage
	CoverageResponse createCoverage(Long planId, CoverageRequest request);

	List<CoverageResponse> listCoverages(Long planId);

	CoverageResponse updateCoverage(Long planId, Long coverageId, CoverageRequest request);

	void deleteCoverage(Long planId, Long coverageId);

	// IMS-313: Exclusions
	ExclusionResponse createExclusion(Long planId, Long coverageId, ExclusionRequest request);

	List<ExclusionResponse> listExclusions(Long planId, Long coverageId);

	ExclusionResponse updateExclusion(Long planId, Long coverageId, Long exclusionId, ExclusionRequest request);

	void deleteExclusion(Long planId, Long coverageId, Long exclusionId);

	// IMS-314: Premium
	PlanResponse configurePremium(Long planId, PremiumConfigRequest request);

	// IMS-315: Eligibility
	PlanResponse configureEligibility(Long planId, EligibilityConfigRequest request);
	// IMS-316: PLAN SUBMISSION FOR APPROVAL
	PlanResponse submitForApproval(Long planId);

	PlanResponse decideApproval(
	    Long planId,
	    PlanApprovalRequest request
	);

	PlanPageResponse approvalQueue(
	    int page,
	    int size,
	    String sortBy,
	    String direction
	);

	PlanResponse activate(Long planId);

	PlanResponse deactivate(Long planId);
	
	PlanAuditPageResponse auditHistory(
		    Long planId,
		    String action,
		    int page,
		    int size
		);

}
