
package com.ims.claim.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.ims.claim.dto.*;
import com.ims.claim.enums.ClaimStatus;
import com.ims.claim.service.ClaimService;
import com.ims.common.response.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class ClaimController {

    private final ClaimService claimService;

    @PostMapping("/claims")
    public ResponseEntity<ApiResponse<ClaimResponse>> create(
            @Valid @RequestBody ClaimCreateRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse.success(
                "Claim registered successfully",
                claimService.create(request)
            )
        );
    }

    @GetMapping("/claims")
    public ResponseEntity<ApiResponse<Page<ClaimResponse>>> search(
            @RequestParam(required = false) ClaimStatus status,
            @PageableDefault(
                size = 20,
                sort = "createdAt",
                direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Claims fetched successfully",
                claimService.search(status, pageable)
            )
        );
    }

    @GetMapping("/claims/{claimId}")
    public ResponseEntity<ApiResponse<ClaimResponse>> getById(
            @PathVariable Long claimId) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Claim details fetched successfully",
                claimService.getById(claimId)
            )
        );
    }

    @GetMapping("/policies/{policyId}/claims")
    public ResponseEntity<ApiResponse<List<ClaimResponse>>> getPolicyClaims(
            @PathVariable Long policyId) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Policy claims fetched successfully",
                claimService.getPolicyClaims(policyId)
            )
        );
    }

    @PostMapping("/claims/{claimId}/review")
    public ResponseEntity<ApiResponse<ClaimResponse>> startReview(
            @PathVariable Long claimId) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Claim moved to review successfully",
                claimService.startReview(claimId)
            )
        );
    }

    @PostMapping("/claims/{claimId}/decision")
    public ResponseEntity<ApiResponse<ClaimResponse>> decide(
            @PathVariable Long claimId,
            @Valid @RequestBody ClaimDecisionRequest request) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Claim decision recorded successfully",
                claimService.decide(claimId, request)
            )
        );
    }

    @PostMapping("/claims/{claimId}/settlement")
    public ResponseEntity<ApiResponse<ClaimResponse>> settle(
            @PathVariable Long claimId,
            @Valid @RequestBody ClaimSettlementRequest request) {

        return ResponseEntity.ok(
            ApiResponse.success(
                "Claim settlement recorded successfully",
                claimService.settle(claimId, request)
            )
        );
    }
}
