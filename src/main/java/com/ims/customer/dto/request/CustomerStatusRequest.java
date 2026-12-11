
package com.ims.customer.dto.request;

import com.ims.customer.enums.CustomerStatus;

import jakarta.validation.constraints.NotNull;

public record CustomerStatusRequest(

    @NotNull(message = "Customer status is required")
    CustomerStatus status

) {
}
