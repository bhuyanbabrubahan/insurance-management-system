
package com.ims.plan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ExclusionRequest(

    @NotBlank(message = "Exclusion code is required")
    @Size(max = 50)
    @Pattern(
        regexp = "^[A-Za-z0-9][A-Za-z0-9_-]{2,49}$",
        message = "Exclusion code must contain 3 to 50 valid characters"
    )
    String exclusionCode,

    @NotBlank(message = "Exclusion name is required")
    @Size(max = 150)
    String exclusionName,

    @Size(max = 2000)
    String description

) {}
