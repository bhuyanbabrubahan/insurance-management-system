
package com.ims.product.dto.response;

import java.time.Instant;

import com.ims.product.enums.ProductDocumentType;

public record ProductDocumentResponse(
        Long id,
        Long productId,
        ProductDocumentType documentType,
        String originalFileName,
        String contentType,
        Long fileSize,
        Long uploadedBy,
        Instant uploadedAt
) {
}
