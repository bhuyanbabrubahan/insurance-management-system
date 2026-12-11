package com.ims.product.service;

import java.util.Map;

import com.ims.product.dto.response.ProductAuditPageResponse;
import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ProductAuditAction;

public interface ProductAuditService {

    void record(
            InsuranceProduct product,
            ProductAuditAction action,
            String details,
            Map<String, Object> oldValues,
            Map<String, Object> newValues
    );

    ProductAuditPageResponse getProductAuditHistory(
            Long productId,
            String action,
            int page,
            int size
    );
}