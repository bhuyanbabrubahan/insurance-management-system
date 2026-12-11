package com.ims.report.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.ims.plan.enums.PremiumFrequency;
import com.ims.policy.enums.QuoteStatus;

public record PremiumReportRow(
        Long id,
        String quoteNumber,
        String customerName,
        String planName,
        BigDecimal sumInsured,
        BigDecimal basePremium,
        BigDecimal taxAmount,
        BigDecimal totalPremium,
        PremiumFrequency frequency,
        QuoteStatus status,
        Instant validUntil,
        Instant createdAt
) {
}