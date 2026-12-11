package com.ims.insurer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InsurerStatusChangeRequest(

    @NotBlank(message = "Remarks are required")
    @Size(max = 1000, message = "Remarks cannot exceed 1000 characters")
    String remarks

) {
}
