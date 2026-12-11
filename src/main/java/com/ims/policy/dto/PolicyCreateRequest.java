package com.ims.policy.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.FutureOrPresent;

public record PolicyCreateRequest(

    @NotNull
    Long quoteId,

    @NotNull
    @FutureOrPresent
    LocalDate policyStartDate,

    @NotNull
    LocalDate policyEndDate

) {
}