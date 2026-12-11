package com.ims.product.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProductDeactivationRequest(

    @NotBlank(message = "Deactivation remarks are required")
    @Size(max = 1000, message = "Remarks cannot exceed 1000 characters")
    String remarks

) {}