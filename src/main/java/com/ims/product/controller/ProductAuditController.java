package com.ims.product.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.ims.common.response.ApiResponse;
import com.ims.product.dto.response.ProductAuditPageResponse;
import com.ims.product.service.ProductAuditService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductAuditController {

    private final ProductAuditService productAuditService;

    @GetMapping("/{productId}/audit-history")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<ProductAuditPageResponse>>
            getProductAuditHistory(

                    @PathVariable Long productId,

                    @RequestParam(defaultValue = "0")
                    int page,

                    @RequestParam(defaultValue = "20")
                    int size,

                    @RequestParam(required = false)
                    String action) {

        ProductAuditPageResponse response =
                productAuditService.getProductAuditHistory(
                        productId,
                        action,
                        page,
                        size
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Product audit history retrieved successfully",
                        response
                )
        );
    }
}