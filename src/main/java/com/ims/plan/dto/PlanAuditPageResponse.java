
package com.ims.plan.dto;

import java.util.List;

public record PlanAuditPageResponse(
    List<PlanAuditResponse> content,
    int page,
    int size,
    long totalElements,
    int totalPages,
    boolean last
) {}
