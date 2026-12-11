package com.ims.product.service;

import com.ims.product.dto.request.ProductRequest;
import com.ims.product.dto.request.ProductUpdateRequest;
import com.ims.product.dto.response.ProductPageResponse;
import com.ims.product.dto.response.ProductResponse;

public interface ProductService {

    ProductResponse registerProduct(
        Long insurerId,
        ProductRequest request
    );
    
    ProductPageResponse getProductsByInsurer(
            Long insurerId,
            int page,
            int size,
            String sortBy,
            String direction
        );
    
    ProductPageResponse searchProducts(
    	    Long insurerId,
    	    String productName,
    	    String productCode,
    	    String category,
    	    String status,
    	    int page,
    	    int size,
    	    String sortBy,
    	    String direction
    	);

    	ProductResponse updateProduct(
    	    Long insurerId,
    	    Long productId,
    	    ProductUpdateRequest request
    	);
}