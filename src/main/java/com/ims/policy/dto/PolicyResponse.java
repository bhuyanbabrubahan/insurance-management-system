package com.ims.policy.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.ims.plan.enums.PremiumFrequency;
import com.ims.policy.enums.PolicyStatus;

public record PolicyResponse(

    Long id,
    String policyNumber,
    Long quoteId,

    Long insurerId,
    Long customerId,
    String customerName,
    Long planId,
    String planName,

    BigDecimal sumInsured,
    BigDecimal basePremium,
    BigDecimal taxRate,
    BigDecimal taxAmount,
    BigDecimal applicableCharges,
    BigDecimal totalPremium,

    PremiumFrequency premiumFrequency,

    LocalDate policyStartDate,
    LocalDate policyEndDate,

    PolicyStatus status,
    Instant issuedAt

) {
}