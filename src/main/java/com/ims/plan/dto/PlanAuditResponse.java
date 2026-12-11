
package com.ims.plan.dto;

import java.time.Instant;

public record PlanAuditResponse(
    Long id,
    Long planId,
    String action,
    String description,
    String oldValue,
    String newValue,
    Long performedBy,
    Instant createdAt
) {}
