
package com.ims.customer.dto.request;

import com.ims.customer.enums.KycStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KycDecisionRequest(

    @NotNull(message = "KYC status is required")
    KycStatus status,

    @Size(max = 1000, message = "Remarks cannot exceed 1000 characters")
    String remarks

) {
}
