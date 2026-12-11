package com.ims.product.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.ims.common.response.ApiResponse;
import com.ims.product.dto.request.ProductApprovalRequest;
import com.ims.product.dto.response.ProductApprovalResponse;
import com.ims.product.service.ProductApprovalService;

import jakarta.validation.Valid;

@RestController
@RequestMapping(
    "/api/v1/insurers/{insurerId}/products/{productId}"
)
public class ProductApprovalController {

    private final ProductApprovalService approvalService;

    public ProductApprovalController(
            ProductApprovalService approvalService) {

        this.approvalService = approvalService;
    }

    // Insurer submits product

    @PostMapping("/submit-for-approval")
    public ResponseEntity<ApiResponse<ProductApprovalResponse>>
            submitForApproval(

            @PathVariable Long insurerId,
            @PathVariable Long productId) {

        ProductApprovalResponse response =
                approvalService.submitForApproval(
                        insurerId,
                        productId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Product submitted for approval successfully",
                        response
                )
        );
    }

    // Only Super Admin can approve or reject

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PostMapping("/approval-decision")
    public ResponseEntity<ApiResponse<ProductApprovalResponse>>
            makeApprovalDecision(

            @PathVariable Long insurerId,
            @PathVariable Long productId,

            @Valid
            @RequestBody ProductApprovalRequest request) {

        ProductApprovalResponse response =
                approvalService.makeApprovalDecision(
                        insurerId,
                        productId,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Product approval decision recorded successfully",
                        response
                )
        );
    }
}