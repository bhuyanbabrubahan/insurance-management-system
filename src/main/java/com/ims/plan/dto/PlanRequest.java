package com.ims.plan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PlanRequest(

    @NotBlank(message = "Plan code is required")
    @Size(max = 50)
    @Pattern(
        regexp = "^[A-Za-z0-9][A-Za-z0-9_-]{2,49}$",
        message = "Plan code must contain 3 to 50 valid characters"
    )
    String planCode,

    @NotBlank(message = "Plan name is required")
    @Size(max = 150)
    String planName,

    @Size(max = 2000)
    String description

) {}