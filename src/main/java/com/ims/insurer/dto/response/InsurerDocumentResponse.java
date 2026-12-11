package com.ims.insurer.dto.response;

import java.time.Instant;

import com.ims.insurer.enums.DocumentVerificationStatus;
import com.ims.insurer.enums.InsurerDocumentType;

public record InsurerDocumentResponse(

        Long id,
        Long insurerId,
        InsurerDocumentType documentType,
        String originalFileName,
        String contentType,
        Long fileSize,
        DocumentVerificationStatus verificationStatus,
        String verificationRemarks,
        Instant uploadedAt,
        Instant reviewedAt

) {}
