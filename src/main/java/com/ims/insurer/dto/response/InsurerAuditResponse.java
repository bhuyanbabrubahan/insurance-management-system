package com.ims.insurer.dto.response;

import java.time.Instant;

public record InsurerAuditResponse(

    Long id,
    Long insurerId,
    String action,
    String description,
    String oldValue,
    String newValue,
    Long performedBy,
    Instant createdAt

) {}
