package com.ims.product.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ims.common.response.ApiResponse;
import com.ims.product.dto.request.ProductRequest;
import com.ims.product.dto.request.ProductUpdateRequest;
import com.ims.product.dto.response.ProductPageResponse;
import com.ims.product.dto.response.ProductResponse;
import com.ims.product.service.ProductService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/insurers/{insurerId}/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    public ResponseEntity<ApiResponse<ProductResponse>>
            registerProduct(
                @PathVariable Long insurerId,
                @Valid @RequestBody ProductRequest request) {

        ProductResponse response =
            productService.registerProduct(
                insurerId,
                request
            );

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(
                "Product registered successfully",
                response
            ));
    }
    
	
	@GetMapping
	public ResponseEntity<ApiResponse<ProductPageResponse>>
	        getProducts(
	
	            @PathVariable Long insurerId,
	
	            @RequestParam(defaultValue = "0") int page,
	
	            @RequestParam(defaultValue = "10") int size,
	
	            @RequestParam(defaultValue = "productName")
	            String sortBy,
	
	            @RequestParam(defaultValue = "asc")
	            String direction
	        ) {
	
	    ProductPageResponse response =
	        productService.getProductsByInsurer(
	            insurerId,
	            page,
	            size,
	            sortBy,
	            direction
	        );
	
	    return ResponseEntity.ok(
	        ApiResponse.success(
	            "Products retrieved successfully",
	            response
	        )
	    );
	}
	
	
	
	
	@PutMapping("/{productId}")
	public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(

	        @PathVariable Long insurerId,
	        @PathVariable Long productId,
	        @Valid @RequestBody ProductUpdateRequest request
	) {

	    ProductResponse response =
	        productService.updateProduct(
	            insurerId,
	            productId,
	            request
	        );

	    return ResponseEntity.ok(
	        ApiResponse.success(
	            "Product updated successfully",
	            response
	        )
	    );
	}

}