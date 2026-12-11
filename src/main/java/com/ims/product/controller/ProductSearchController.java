package com.ims.product.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ims.common.response.ApiResponse;
import com.ims.product.dto.response.ProductPageResponse;
import com.ims.product.service.ProductService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductSearchController {

    private final ProductService productService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<ProductPageResponse>> searchAllProducts(

            @RequestParam(required = false) Long insurerId,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) String productCode,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "productName") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {

        ProductPageResponse response =
            productService.searchProducts(
                insurerId,
                productName,
                productCode,
                category,
                status,
                page,
                size,
                sortBy,
                direction
            );

        return ResponseEntity.ok(
            ApiResponse.success(
                "Products searched successfully",
                response
            )
        );
    }
}