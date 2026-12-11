package com.ims.product.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProductUpdateRequest(

    @NotBlank(message = "Product name is required")
    @Size(max = 150, message = "Product name cannot exceed 150 characters")
    String productName,

    @NotBlank(message = "Product code is required")
    @Size(max = 50, message = "Product code cannot exceed 50 characters")
    @Pattern(
        regexp = "^[A-Za-z0-9][A-Za-z0-9_-]{2,49}$",
        message = "Product code must contain 3 to 50 valid characters"
    )
    String productCode,

    @NotBlank(message = "Product category is required")
    @Pattern(
        regexp = "MOTOR|HEALTH|LIFE|TRAVEL",
        message = "Category must be MOTOR, HEALTH, LIFE or TRAVEL"
    )
    String productCategory,

    @Size(max = 2000, message = "Description cannot exceed 2000 characters")
    String description,

    @NotNull(message = "Effective from date is required")
    LocalDate effectiveFrom,

    @NotNull(message = "Effective to date is required")
    LocalDate effectiveTo

) {
}