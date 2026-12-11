package com.ims.product.dto.response;

import java.time.Instant;
import java.time.LocalDate;

import com.ims.product.enums.ProductCategory;
import com.ims.product.enums.ProductStatus;

public record ProductApprovalResponse(

        Long productId,

        Long insurerId,

        String insurerName,

        String productName,

        String productCode,

        ProductCategory productCategory,

        String description,

        LocalDate effectiveFrom,

        LocalDate effectiveTo,

        ProductStatus status,

        Instant submittedAt,

        Instant decisionAt,

        String decisionRemarks

) {
}