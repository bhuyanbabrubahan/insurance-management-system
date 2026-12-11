
package com.ims.plan.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

public record EligibilityConfigRequest(

    @NotNull(message = "Minimum entry age is required")
    @Min(value = 0, message = "Minimum age cannot be negative")
    @Max(value = 120, message = "Minimum age cannot exceed 120")
    Integer minEntryAge,

    @NotNull(message = "Maximum entry age is required")
    @Min(value = 0, message = "Maximum age cannot be negative")
    @Max(value = 120, message = "Maximum age cannot exceed 120")
    Integer maxEntryAge,

    @NotNull(message = "Minimum sum insured is required")
    @DecimalMin(value = "0.01")
    @Digits(integer = 13, fraction = 2)
    BigDecimal minSumInsured,

    @NotNull(message = "Maximum sum insured is required")
    @DecimalMin(value = "0.01")
    @Digits(integer = 13, fraction = 2)
    BigDecimal maxSumInsured,

    @NotBlank(message = "Eligibility criteria is required")
    @Size(max = 2000)
    String eligibilityCriteria

) {}
