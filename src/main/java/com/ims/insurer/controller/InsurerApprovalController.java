
package com.ims.insurer.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ims.common.response.ApiResponse;
import com.ims.insurer.dto.request.InsurerRejectionRequest;
import com.ims.insurer.dto.response.InsurerDecisionResponse;
import com.ims.insurer.service.InsurerApprovalService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/insurers")
public class InsurerApprovalController {

    private final InsurerApprovalService approvalService;

    public InsurerApprovalController(
            InsurerApprovalService approvalService) {
        this.approvalService = approvalService;
    }

    @PostMapping("/{insurerId}/approval")
    public ResponseEntity<ApiResponse<InsurerDecisionResponse>> approve(
            @PathVariable Long insurerId) {

        InsurerDecisionResponse response =
            approvalService.approveInsurer(insurerId);

        return ResponseEntity.ok(
            ApiResponse.success("Insurer approved successfully", response)
        );
    }

    @PostMapping("/{insurerId}/rejection")
    public ResponseEntity<ApiResponse<InsurerDecisionResponse>> reject(
            @PathVariable Long insurerId,
            @Valid @RequestBody InsurerRejectionRequest request) {

        InsurerDecisionResponse response =
            approvalService.rejectInsurer(insurerId, request);

        return ResponseEntity.ok(
            ApiResponse.success("Insurer rejected successfully", response)
        );
    }
    

	@PostMapping("/{insurerId}/resubmission")
	public ResponseEntity<ApiResponse<InsurerDecisionResponse>> resubmit(
	        @PathVariable Long insurerId) {
	
	    InsurerDecisionResponse response =
	        approvalService.resubmitInsurer(insurerId);
	
	    return ResponseEntity.ok(
	        ApiResponse.success(
	            "Insurer resubmitted successfully",
	            response
	        )
	    );
	}

}
