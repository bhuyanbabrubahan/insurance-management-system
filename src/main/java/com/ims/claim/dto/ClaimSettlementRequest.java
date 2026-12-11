
package com.ims.claim.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClaimSettlementRequest(

    @NotBlank
    @Size(max = 100)
    String settlementReference

) {}
