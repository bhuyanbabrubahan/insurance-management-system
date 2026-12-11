package com.ims.document.dto;

import java.time.Instant;

import com.ims.document.enums.PolicyDocumentType;
import com.ims.insurer.enums.DocumentVerificationStatus;

public record PolicyDocumentResponse(
        Long id,
        Long policyId,
        Long claimId,
        PolicyDocumentType documentType,
        String originalFileName,
        String contentType,
        Long fileSize,
        Long uploadedBy,
        Instant uploadedAt,
        DocumentVerificationStatus verificationStatus,
        String verificationRemarks,
        Instant reviewedAt
) {
}