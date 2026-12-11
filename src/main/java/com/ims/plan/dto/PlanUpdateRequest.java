package com.ims.plan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PlanUpdateRequest(

    @NotBlank
    @Size(max = 50)
    @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9_-]{2,49}$")
    String planCode,

    @NotBlank
    @Size(max = 150)
    String planName,

    @Size(max = 2000)
    String description

) {}