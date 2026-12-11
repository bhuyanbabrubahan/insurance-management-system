
package com.ims.plan.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record CoverageResponse(
    Long id,
    Long planId,
    String coverageCode,
    String coverageName,
    String description,
    BigDecimal coverageLimit,
    BigDecimal deductibleAmount,
    Instant createdAt,
    Instant updatedAt
) {}
