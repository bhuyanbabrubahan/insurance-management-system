package com.ims.report.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.ims.policy.enums.PolicyStatus;

public record PolicyReportRow(
        Long id,
        String policyNumber,
        String customerName,
        String planName,
        PolicyStatus status,
        BigDecimal sumInsured,
        BigDecimal totalPremium,
        LocalDate policyStartDate,
        LocalDate policyEndDate,
        Instant createdAt
) {
}