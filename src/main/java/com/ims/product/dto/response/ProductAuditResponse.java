package com.ims.product.dto.response;

import java.time.Instant;

import com.ims.product.enums.ProductAuditAction;

public record ProductAuditResponse(
        Long id,
        Long productId,
        Long insurerId,
        Long actorId,
        ProductAuditAction action,
        String details,
        String oldValues,
        String newValues,
        Instant createdAt
) {
}