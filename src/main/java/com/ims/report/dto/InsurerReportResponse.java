package com.ims.report.dto;

import java.time.Instant;

import com.ims.insurer.enums.InsurerStatus;

public record InsurerReportResponse(
        Long id,
        String insurerCode,
        String companyName,
        String registrationNumber,
        String contactEmail,
        String contactPhone,
        InsurerStatus status,
        Instant createdAt
) {
}