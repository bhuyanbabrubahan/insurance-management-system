
package com.ims.plan.dto;

import java.time.Instant;

public record ExclusionResponse(
    Long id,
    Long coverageId,
    String exclusionCode,
    String exclusionName,
    String description,
    Instant createdAt,
    Instant updatedAt
) {}
