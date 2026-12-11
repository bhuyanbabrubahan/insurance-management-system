
package com.ims.claim.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.*;

public record ClaimCreateRequest(

    @NotNull
    @Positive
    Long policyId,

    @NotBlank
    @Size(max = 50)
    String claimType,

    @NotNull
    @PastOrPresent
    LocalDate incidentDate,

    @NotBlank
    @Size(max = 2000)
    String description,

    @NotNull
    @DecimalMin("0.01")
    BigDecimal claimedAmount

) {}
