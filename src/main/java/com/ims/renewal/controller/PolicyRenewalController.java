package com.ims.renewal.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ims.common.response.ApiResponse;
import com.ims.renewal.dto.PolicyRenewalResponse;
import com.ims.renewal.dto.RenewalEligibilityResponse;
import com.ims.renewal.service.PolicyRenewalService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class PolicyRenewalController {

    private final PolicyRenewalService renewalService;

    @GetMapping("/policies/{policyId}/renewal-eligibility")
    public ResponseEntity<ApiResponse<RenewalEligibilityResponse>>
            checkEligibility(@PathVariable Long policyId) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Renewal eligibility fetched successfully",
                renewalService.checkEligibility(policyId)
            )
        );
    }

    @PostMapping("/policies/{policyId}/renewal-quote")
    public ResponseEntity<ApiResponse<PolicyRenewalResponse>>
            createRenewalQuote(@PathVariable Long policyId) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse.success(
                "Renewal quote created successfully",
                renewalService.createRenewalQuote(policyId)
            )
        );
    }

    @PostMapping("/renewals/{renewalId}/confirm")
    public ResponseEntity<ApiResponse<PolicyRenewalResponse>>
            confirmRenewal(@PathVariable Long renewalId) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse.success(
                "Renewal confirmed and new policy created successfully",
                renewalService.confirmRenewal(renewalId)
            )
        );
    }

    @GetMapping("/policies/{policyId}/renewals")
    public ResponseEntity<ApiResponse<List<PolicyRenewalResponse>>>
            getRenewalHistory(@PathVariable Long policyId) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Policy renewal history fetched successfully",
                renewalService.getRenewalHistory(policyId)
            )
        );
    }

    @GetMapping("/renewals/{renewalId}")
    public ResponseEntity<ApiResponse<PolicyRenewalResponse>>
            getRenewal(@PathVariable Long renewalId) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Renewal details fetched successfully",
                renewalService.getRenewal(renewalId)
            )
        );
    }
}