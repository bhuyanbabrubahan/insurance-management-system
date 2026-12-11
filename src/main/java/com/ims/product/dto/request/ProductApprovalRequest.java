package com.ims.product.dto.request;

import com.ims.product.enums.ApprovalDecision;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductApprovalRequest(

        @NotNull(message = "Approval decision is required")
        ApprovalDecision decision,

        @Size(
            max = 1000,
            message = "Remarks cannot exceed 1000 characters"
        )
        String remarks

) {
}