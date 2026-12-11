
package com.ims.insurer.dto.response;

import java.time.Instant;

import com.ims.insurer.enums.InsurerStatus;

public record InsurerResponse(

    Long id,
    String insurerCode,
    String companyName,
    String registrationNumber,
    String contactEmail,
    String contactPhone,
    String address,
    InsurerStatus status,
    Instant createdAt,
    Instant updatedAt

) {}
