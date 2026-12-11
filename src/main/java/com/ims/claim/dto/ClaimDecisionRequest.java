
package com.ims.claim.dto;

import java.math.BigDecimal;

import com.ims.claim.enums.ClaimStatus;

import jakarta.validation.constraints.*;

public record ClaimDecisionRequest(

    @NotNull
    ClaimStatus decision,

    @DecimalMin("0.01")
    BigDecimal approvedAmount,

    @Size(max = 1000)
    String remarks

) {}
