
package com.ims.customer.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerCreateRequest(

    Long insurerId,

    @NotBlank(message = "Customer name is required")
    @Size(max = 150, message = "Name cannot exceed 150 characters")
    String fullName,

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email")
    @Size(max = 150)
    String email,

    @NotBlank(message = "Phone is required")
    @Pattern(
        regexp = "^[0-9+()\\- ]{7,20}$",
        message = "Please provide a valid phone number"
    )
    String phone,

    @Pattern(
        regexp = "^[0-9+()\\- ]{7,20}$",
        message = "Please provide a valid alternate phone number"
    )
    String alternatePhone,

    @Past(message = "Date of birth must be in the past")
    LocalDate dateOfBirth,

    @Pattern(
        regexp = "MALE|FEMALE|OTHER|PREFER_NOT_TO_SAY",
        flags = Pattern.Flag.CASE_INSENSITIVE,
        message = "Gender must be MALE, FEMALE, OTHER or PREFER_NOT_TO_SAY"
    )
    String gender,

    @Size(max = 500)
    String address,

    @Size(max = 100)
    String city,

    @Size(max = 100)
    String state,

    @Size(max = 20)
    String postalCode,

    @Size(max = 100)
    String country

) {
}
