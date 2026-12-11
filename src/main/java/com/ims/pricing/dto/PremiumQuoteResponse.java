package com.ims.pricing.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.ims.plan.enums.PremiumFrequency;
import com.ims.policy.enums.QuoteStatus;

public record PremiumQuoteResponse(

    Long id,
    String quoteNumber,

    Long insurerId,
    Long customerId,
    Long planId,

    BigDecimal sumInsured,
    BigDecimal basePremium,
    BigDecimal taxRate,
    BigDecimal taxAmount,
    BigDecimal applicableCharges,
    BigDecimal totalPremium,

    PremiumFrequency premiumFrequency,
    QuoteStatus status,

    Instant validUntil

) {
}