package com.ims.payment.dto;

import com.ims.payment.enums.PaymentStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PaymentSettlementRequest(

    @NotNull
    PaymentStatus status,

    @Size(max = 100)
    String providerReference,

    @Size(max = 1000)
    String failureReason

) {
}