package com.ims.product.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.ims.common.response.ApiResponse;
import com.ims.product.dto.request.ProductDeactivationRequest;
import com.ims.product.dto.response.ProductLifecycleResponse;
import com.ims.product.service.ProductLifecycleService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductLifecycleController {

    private final ProductLifecycleService lifecycleService;

    @PostMapping("/{productId}/activate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ProductLifecycleResponse>>
            activateProduct(@PathVariable Long productId) {

        ProductLifecycleResponse response =
                lifecycleService.activateProduct(productId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Product activated successfully",
                        response
                )
        );
    }

    @PostMapping("/{productId}/deactivate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ProductLifecycleResponse>>
            deactivateProduct(

                    @PathVariable Long productId,

                    @Valid @RequestBody
                    ProductDeactivationRequest request) {

        ProductLifecycleResponse response =
                lifecycleService.deactivateProduct(
                        productId,
                        request.remarks().trim()
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Product deactivated successfully",
                        response
                )
        );
    }
}