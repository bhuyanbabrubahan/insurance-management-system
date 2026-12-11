package com.ims.payment.dto;

import com.ims.payment.enums.PaymentMethod;

import jakarta.validation.constraints.NotNull;

public record PaymentInitiateRequest(

    @NotNull
    Long policyId,

    @NotNull
    PaymentMethod paymentMethod

) {
}