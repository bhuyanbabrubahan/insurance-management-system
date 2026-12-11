package com.ims.report.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.ims.payment.enums.PaymentMethod;
import com.ims.payment.enums.PaymentStatus;

public record PaymentReportRow(
        Long id,
        String paymentReference,
        String receiptNumber,
        String policyNumber,
        BigDecimal amount,
        PaymentMethod paymentMethod,
        PaymentStatus status,
        Instant initiatedAt,
        Instant paidAt
) {
}