
package com.ims.plan.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

public record CoverageRequest(

    @NotBlank(message = "Coverage code is required")
    @Size(max = 50)
    @Pattern(
        regexp = "^[A-Za-z0-9][A-Za-z0-9_-]{2,49}$",
        message = "Coverage code must contain 3 to 50 valid characters"
    )
    String coverageCode,

    @NotBlank(message = "Coverage name is required")
    @Size(max = 150)
    String coverageName,

    @Size(max = 2000)
    String description,

    @NotNull(message = "Coverage limit is required")
    @DecimalMin(value = "0.01", message = "Coverage limit must be greater than zero")
    @Digits(integer = 13, fraction = 2)
    BigDecimal coverageLimit,

    @NotNull(message = "Deductible amount is required")
    @DecimalMin(value = "0.00", message = "Deductible cannot be negative")
    @Digits(integer = 13, fraction = 2)
    BigDecimal deductibleAmount

) {}
