package com.ims.product.service;

import com.ims.product.dto.response.ProductLifecycleResponse;

public interface ProductLifecycleService {

    ProductLifecycleResponse activateProduct(Long productId);

    ProductLifecycleResponse deactivateProduct(
            Long productId,
            String remarks
    );
}