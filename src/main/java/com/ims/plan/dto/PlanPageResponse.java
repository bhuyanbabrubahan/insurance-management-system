package com.ims.plan.dto;

import java.util.List;

public record PlanPageResponse(
    List<PlanResponse> content,
    int pageNumber,
    int pageSize,
    long totalElements,
    int totalPages,
    boolean last
) {}