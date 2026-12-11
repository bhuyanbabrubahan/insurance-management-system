package com.ims.renewal.dto;

import java.time.LocalDate;

public record RenewalEligibilityResponse(

    Long policyId,
    String policyNumber,
    boolean eligible,
    String reason,
    LocalDate policyEndDate,
    LocalDate eligibleFrom,
    LocalDate eligibleUntil

) {
}