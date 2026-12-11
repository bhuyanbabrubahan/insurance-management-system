package com.ims.insurer.mapper;

import org.springframework.stereotype.Component;

import com.ims.insurer.dto.response.InsurerDocumentResponse;
import com.ims.insurer.entity.InsurerDocument;

@Component
public class InsurerDocumentMapper {

    public InsurerDocumentResponse toResponse(
            InsurerDocument document) {

        return new InsurerDocumentResponse(
                document.getId(),
                document.getInsurer().getId(),
                document.getDocumentType(),
                document.getOriginalFileName(),
                document.getContentType(),
                document.getFileSize(),
                document.getVerificationStatus(),
                document.getVerificationRemarks(),
                document.getUploadedAt(),
                document.getReviewedAt()
        );
    }
}
