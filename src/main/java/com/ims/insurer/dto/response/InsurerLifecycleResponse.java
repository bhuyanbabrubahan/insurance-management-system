package com.ims.insurer.dto.response;

import java.time.Instant;

import com.ims.insurer.enums.InsurerStatus;

public record InsurerLifecycleResponse(
    Long insurerId,
    String insurerCode,
    String companyName,
    InsurerStatus status,
    String statusRemarks,
    Instant statusChangedAt
) {
}
