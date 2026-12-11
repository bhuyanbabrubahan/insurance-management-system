
package com.ims.customer.dto.response;

import java.time.Instant;
import java.time.LocalDate;

import com.ims.customer.enums.CustomerStatus;
import com.ims.customer.enums.KycStatus;

public record CustomerResponse(

    Long id,
    String customerCode,
    Long insurerId,

    String fullName,
    String email,
    String phone,
    String alternatePhone,

    LocalDate dateOfBirth,
    String gender,

    String address,
    String city,
    String state,
    String postalCode,
    String country,

    KycStatus kycStatus,
    String kycRemarks,

    CustomerStatus status,

    Instant createdAt,
    Instant updatedAt

) {
}
