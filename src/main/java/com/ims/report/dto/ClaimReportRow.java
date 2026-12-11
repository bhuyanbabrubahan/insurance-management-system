package com.ims.report.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ClaimReportRow(
        Long id,
        String claimNumber,
        Long policyId,
        String claimType,
        LocalDate incidentDate,
        BigDecimal claimedAmount,
        BigDecimal approvedAmount,
        String status,
        String settlementReference,
        Instant createdAt,
        Instant settledAt
) {
}