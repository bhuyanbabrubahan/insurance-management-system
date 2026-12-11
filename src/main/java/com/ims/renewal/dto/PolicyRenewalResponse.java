package com.ims.renewal.dto;

import java.time.Instant;
import java.time.LocalDate;

import com.ims.renewal.enums.PolicyRenewalStatus;

public record PolicyRenewalResponse(

    Long id,
    Long oldPolicyId,
    String oldPolicyNumber,

    Long quoteId,

    Long renewedPolicyId,
    String renewedPolicyNumber,

    Integer renewalNumber,
    PolicyRenewalStatus status,

    LocalDate eligibleFrom,
    Instant requestedAt,
    Instant completedAt

) {
}