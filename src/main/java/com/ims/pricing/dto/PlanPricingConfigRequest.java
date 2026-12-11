package com.ims.pricing.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record PlanPricingConfigRequest(

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 13, fraction = 2)
    BigDecimal baseSumInsured,

    @NotNull
    @DecimalMin("0.00")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    BigDecimal taxRate,

    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 13, fraction = 2)
    BigDecimal applicableCharges

) {
}