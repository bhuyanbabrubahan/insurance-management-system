package com.ims.insurer.dto.response;

import java.util.List;

public record InsurerAuditPageResponse(

    List<InsurerAuditResponse> content,
    int pageNumber,
    int pageSize,
    long totalElements,
    int totalPages,
    boolean last

) {}
