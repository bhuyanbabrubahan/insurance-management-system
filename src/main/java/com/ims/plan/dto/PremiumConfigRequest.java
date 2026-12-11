
package com.ims.plan.dto;

import java.math.BigDecimal;

import com.ims.plan.enums.PremiumFrequency;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record PremiumConfigRequest(

    @NotNull(message = "Base premium is required")
    @DecimalMin(value = "0.01", message = "Base premium must be greater than zero")
    @Digits(integer = 13, fraction = 2)
    BigDecimal basePremium,

    @NotNull(message = "Premium frequency is required")
    PremiumFrequency premiumFrequency

) {}
