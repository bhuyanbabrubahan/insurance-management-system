package com.ims.payment.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.ims.payment.enums.PaymentMethod;
import com.ims.payment.enums.PaymentStatus;

public record PaymentResponse(

    Long id,
    String paymentReference,
    String receiptNumber,

    Long policyId,
    String policyNumber,

    Long insurerId,

    BigDecimal amount,
    PaymentMethod paymentMethod,
    PaymentStatus status,

    String providerReference,
    String failureReason,

    Instant initiatedAt,
    Instant paidAt

) {
}