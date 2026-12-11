package com.ims.product.dto.response;

import java.time.Instant;
import java.time.LocalDate;

import com.ims.product.enums.ProductCategory;
import com.ims.product.enums.ProductStatus;

public record ProductLifecycleResponse(
        Long productId,
        Long insurerId,
        String productName,
        String productCode,
        ProductCategory productCategory,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        ProductStatus status,
        Instant activatedAt,
        Instant deactivatedAt
) {
}