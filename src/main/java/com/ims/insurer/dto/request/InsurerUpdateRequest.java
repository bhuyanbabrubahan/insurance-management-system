
package com.ims.insurer.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InsurerUpdateRequest(

        @NotBlank(message = "Company name is required")
        @Size(max = 150, message = "Company name cannot exceed 150 characters")
        String companyName,

        @NotBlank(message = "Registration number is required")
        @Size(max = 100, message = "Registration number cannot exceed 100 characters")
        String registrationNumber,

        @NotBlank(message = "Contact email is required")
        @Email(message = "Please provide a valid email")
        @Size(max = 150, message = "Email cannot exceed 150 characters")
        String contactEmail,

        @NotBlank(message = "Contact phone is required")
        @Size(max = 20, message = "Phone cannot exceed 20 characters")
        String contactPhone,

        @NotBlank(message = "Address is required")
        @Size(max = 500, message = "Address cannot exceed 500 characters")
        String address

) {}
