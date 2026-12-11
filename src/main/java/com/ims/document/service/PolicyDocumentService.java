package com.ims.document.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.ims.document.dto.PolicyDocumentDownload;
import com.ims.document.dto.PolicyDocumentResponse;
import com.ims.document.enums.PolicyDocumentType;
import com.ims.insurer.dto.request.DocumentVerificationRequest;

public interface PolicyDocumentService {

    PolicyDocumentResponse upload(
            Long insurerId,
            Long policyId,
            Long claimId,
            PolicyDocumentType documentType,
            MultipartFile file
    );

    List<PolicyDocumentResponse> getDocuments(
            Long insurerId,
            Long policyId,
            Long claimId
    );

    PolicyDocumentResponse getDocument(
            Long insurerId,
            Long policyId,
            Long documentId
    );

    PolicyDocumentDownload download(
            Long insurerId,
            Long policyId,
            Long documentId
    );

    PolicyDocumentResponse verify(
            Long insurerId,
            Long policyId,
            Long documentId,
            DocumentVerificationRequest request
    );

    void delete(
            Long insurerId,
            Long policyId,
            Long documentId
    );
}