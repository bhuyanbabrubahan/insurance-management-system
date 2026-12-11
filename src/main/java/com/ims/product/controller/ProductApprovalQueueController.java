package com.ims.product.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ims.common.response.ApiResponse;
import com.ims.product.dto.response.ProductApprovalResponse;
import com.ims.product.service.ProductApprovalService;

@RestController
@RequestMapping("/api/v1/products/approval-queue")
public class ProductApprovalQueueController {

    private final ProductApprovalService approvalService;

    public ProductApprovalQueueController(
            ProductApprovalService approvalService) {

        this.approvalService = approvalService;
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<List<ProductApprovalResponse>>>
            getPendingApprovals() {

        List<ProductApprovalResponse> response =
                approvalService.getPendingApprovals();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Pending product approvals retrieved successfully",
                        response
                )
        );
    }
}