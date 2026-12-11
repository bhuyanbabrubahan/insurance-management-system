package com.ims.product.dto.response;

import java.util.List;

public record ProductAuditPageResponse(
        List<ProductAuditResponse> content,
        int pageNumber,
        int pageSize,
        long totalElements,
        int totalPages,
        boolean last
) {
}