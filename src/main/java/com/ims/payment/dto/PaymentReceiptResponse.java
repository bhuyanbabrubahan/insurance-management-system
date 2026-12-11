package com.ims.payment.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentReceiptResponse(

    String receiptNumber,
    String paymentReference,

    String policyNumber,
    Long customerId,

    BigDecimal amount,
    String paymentMethod,
    Instant paidAt,
    String paymentStatus

) {
}