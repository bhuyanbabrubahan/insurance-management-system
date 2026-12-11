
package com.ims.plan.dto;

import com.ims.plan.enums.PlanApprovalDecision;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PlanApprovalRequest(

    @NotNull(message = "Decision is required")
    PlanApprovalDecision decision,

    @NotBlank(message = "Approval remarks are required")
    @Size(max = 1000, message = "Remarks cannot exceed 1000 characters")
    String remarks

) {}
