
package com.ims.insurer.dto.request;

import com.ims.insurer.enums.DocumentVerificationDecision;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DocumentVerificationRequest(

        @NotNull(message = "Verification decision is required")
        DocumentVerificationDecision decision,

        @Size(max = 1000, message = "Remarks cannot exceed 1000 characters")
        String remarks

) {}
