package com.ims.report.dto;

import java.math.BigDecimal;

public record DashboardReportResponse(
        long totalPolicies,
        long activePolicies,
        long expiredPolicies,
        long pendingPolicies,

        long totalQuotes,
        long quotedCount,
        BigDecimal totalQuotedPremium,

        long totalPayments,
        long successfulPayments,
        long failedPayments,
        BigDecimal totalCollectedAmount,

        long totalClaims,
        long settledClaims,
        BigDecimal totalClaimedAmount,
        BigDecimal totalSettledAmount
) {
}