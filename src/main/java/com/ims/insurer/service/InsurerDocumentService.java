
package com.ims.insurer.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.ims.insurer.dto.request.DocumentVerificationRequest;
import com.ims.insurer.dto.response.InsurerDocumentDownload;
import com.ims.insurer.dto.response.InsurerDocumentResponse;
import com.ims.insurer.enums.InsurerDocumentType;

public interface InsurerDocumentService {

    InsurerDocumentResponse uploadDocument(
            Long insurerId,
            InsurerDocumentType documentType,
            MultipartFile file
    );

    List<InsurerDocumentResponse> getInsurerDocuments(
            Long insurerId
    );

    InsurerDocumentDownload downloadDocument(
            Long insurerId,
            Long documentId
    );
    
    List<InsurerDocumentResponse> getPendingDocuments();

    InsurerDocumentResponse verifyDocument(
            Long insurerId,
            Long documentId,
            DocumentVerificationRequest request
    );
}
