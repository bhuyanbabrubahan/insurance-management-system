package com.ims.plan.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.ims.plan.enums.PlanStatus;
import com.ims.plan.enums.PremiumFrequency;

public record PlanResponse(
    Long id,
    Long productId,
    String planCode,
    String planName,
    String description,
    PlanStatus status,
    BigDecimal basePremium,
    PremiumFrequency premiumFrequency,
    Integer minEntryAge,
    Integer maxEntryAge,
    BigDecimal minSumInsured,
    BigDecimal maxSumInsured,
    String eligibilityCriteria,
    Instant createdAt,
    Instant updatedAt,
    Instant submittedAt,
    Instant decisionAt,
    String decisionRemarks,
    Instant activatedAt
) {}