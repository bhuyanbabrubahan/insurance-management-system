
package com.ims.claim.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.ims.claim.enums.ClaimStatus;

public record ClaimResponse(

    Long id,
    String claimNumber,

    Long policyId,
    String policyNumber,
    Long customerId,
    Long insurerId,

    String claimType,
    String description,
    LocalDate incidentDate,

    BigDecimal claimedAmount,
    BigDecimal approvedAmount,

    ClaimStatus status,

    Long reviewedBy,
    String reviewRemarks,
    Instant reviewStartedAt,
    Instant decisionAt,

    String settlementReference,
    Instant settledAt,
    Long settledBy,

    Instant submittedAt

) {}
