
package com.ims.insurer.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.storage.FileStorageService;
import com.ims.insurer.dto.request.DocumentVerificationRequest;
import com.ims.insurer.dto.response.InsurerDocumentDownload;
import com.ims.insurer.dto.response.InsurerDocumentResponse;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.entity.InsurerDocument;
import com.ims.insurer.enums.DocumentVerificationDecision;
import com.ims.insurer.enums.DocumentVerificationStatus;
import com.ims.insurer.enums.InsurerDocumentType;
import com.ims.insurer.mapper.InsurerDocumentMapper;
import com.ims.insurer.repository.InsurerDocumentRepository;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.insurer.service.InsurerAuditService;
import com.ims.insurer.service.InsurerDocumentService;
import com.ims.insurer.validation.InsurerDocumentValidator;

@Service
@Transactional(readOnly = true)
public class InsurerDocumentServiceImpl
        implements InsurerDocumentService {

    private final InsurerRepository insurerRepository;
    private final InsurerDocumentRepository documentRepository;
    private final InsurerDocumentMapper documentMapper;
    private final InsurerDocumentValidator documentValidator;
    private final FileStorageService fileStorageService;
    private final InsurerAuditService auditService;

    public InsurerDocumentServiceImpl(
            InsurerRepository insurerRepository,
            InsurerDocumentRepository documentRepository,
            InsurerDocumentMapper documentMapper,
            InsurerDocumentValidator documentValidator,
            FileStorageService fileStorageService,
            InsurerAuditService auditService) {

        this.insurerRepository = insurerRepository;
        this.documentRepository = documentRepository;
        this.documentMapper = documentMapper;
        this.documentValidator = documentValidator;
        this.fileStorageService = fileStorageService;
        this.auditService = auditService;
    }

    // IMS-205: Upload Insurer Document

    @Override
    @Transactional
    public InsurerDocumentResponse uploadDocument(
            Long insurerId,
            InsurerDocumentType documentType,
            MultipartFile file) {

        Insurer insurer = insurerRepository.findById(insurerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Insurer not found with id: " + insurerId
                        )
                );

        String extension =
                documentValidator.validateAndGetExtension(file);

        String contentType =
                documentValidator.getContentType(extension);

        String documentReference =
                fileStorageService.store(file, extension);

        try {

            InsurerDocument document = new InsurerDocument();

            document.setInsurer(insurer);
            document.setDocumentType(documentType);
            document.setDocumentReference(documentReference);
            document.setOriginalFileName(getSafeOriginalFileName(file));
            document.setContentType(contentType);
            document.setFileSize(file.getSize());
            document.setVerificationStatus(
                    DocumentVerificationStatus.PENDING
            );

            InsurerDocument savedDocument =
                    documentRepository.save(document);

            // IMS-209: Record document upload audit
            auditService.recordAudit(
                    insurerId,
                    "DOCUMENT_UPLOADED",
                    "Insurer document uploaded: "
                            + savedDocument.getDocumentType()
                            + ", document ID: "
                            + savedDocument.getId(),
                    null,
                    "documentId=" + savedDocument.getId()
                            + "; documentType=" + savedDocument.getDocumentType()
                            + "; verificationStatus=PENDING",
                    null
            );

            return documentMapper.toResponse(savedDocument);

        } catch (RuntimeException ex) {

            // If DB operation or audit operation fails,
            // remove the stored file.
            try {
                fileStorageService.delete(documentReference);
            } catch (RuntimeException cleanupException) {
                ex.addSuppressed(cleanupException);
            }

            throw ex;
        }
    }

    // Get Insurer Documents

    @Override
    public List<InsurerDocumentResponse> getInsurerDocuments(
            Long insurerId) {

        if (!insurerRepository.existsById(insurerId)) {
            throw new ResourceNotFoundException(
                    "Insurer not found with id: " + insurerId
            );
        }

        return documentRepository
                .findByInsurerIdOrderByUploadedAtDesc(insurerId)
                .stream()
                .map(documentMapper::toResponse)
                .toList();
    }

    // Download Insurer Document

    @Override
    public InsurerDocumentDownload downloadDocument(
            Long insurerId,
            Long documentId) {

        InsurerDocument document = documentRepository
                .findByIdAndInsurerId(documentId, insurerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Document not found with id: " + documentId
                        )
                );

        Resource resource = fileStorageService.loadAsResource(
                document.getDocumentReference()
        );

        return new InsurerDocumentDownload(
                resource,
                document.getOriginalFileName(),
                document.getContentType()
        );
    }

    // Get Safe Original File Name

    private String getSafeOriginalFileName(MultipartFile file) {

        String originalName = file.getOriginalFilename();

        if (originalName == null) {
            return "document";
        }

        String safeName = originalName.replace("\\", "/");

        safeName = safeName.substring(
                safeName.lastIndexOf('/') + 1
        );

        safeName = safeName.replaceAll("[\\p{Cntrl}]", "_");

        return safeName;
    }

    // IMS-206: Get Pending Documents

    @Override
    public List<InsurerDocumentResponse> getPendingDocuments() {

        return documentRepository
                .findByVerificationStatusOrderByUploadedAtAsc(
                        DocumentVerificationStatus.PENDING
                )
                .stream()
                .map(documentMapper::toResponse)
                .toList();
    }

    // IMS-206: Verify or Reject Document

    @Override
    @Transactional
    public InsurerDocumentResponse verifyDocument(
            Long insurerId,
            Long documentId,
            DocumentVerificationRequest request) {

        InsurerDocument document = documentRepository
                .findByIdAndInsurerId(documentId, insurerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Document not found with id: " + documentId
                        )
                );

        if (document.getVerificationStatus()
                != DocumentVerificationStatus.PENDING) {

            throw new IllegalArgumentException(
                    "Only pending documents can be verified or rejected"
            );
        }

        if (request.decision() == DocumentVerificationDecision.REJECTED
                && (request.remarks() == null
                    || request.remarks().isBlank())) {

            throw new IllegalArgumentException(
                    "Remarks are required when rejecting a document"
            );
        }

        // Capture old status before updating
        String oldStatus =
                document.getVerificationStatus().name();

        if (request.decision() == DocumentVerificationDecision.VERIFIED) {

            document.setVerificationStatus(
                    DocumentVerificationStatus.VERIFIED
            );

        } else {

            document.setVerificationStatus(
                    DocumentVerificationStatus.REJECTED
            );
        }

        document.setVerificationRemarks(request.remarks());
        document.setReviewedAt(Instant.now());

        InsurerDocument updatedDocument =
                documentRepository.save(document);

        // Determine audit action
        String auditAction =
                request.decision() == DocumentVerificationDecision.VERIFIED
                        ? "DOCUMENT_VERIFIED"
                        : "DOCUMENT_REJECTED";

        // IMS-209: Record document verification audit
        auditService.recordAudit(
                insurerId,
                auditAction,
                "Document " + documentId
                        + " " + updatedDocument.getVerificationStatus()
                        + ". Remarks: " + request.remarks(),
                oldStatus,
                updatedDocument.getVerificationStatus().name(),
                null
        );

        return documentMapper.toResponse(updatedDocument);
    }
}
