package com.ims.document.service.impl;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.common.storage.FileStorageService;
import com.ims.document.dto.PolicyDocumentDownload;
import com.ims.document.dto.PolicyDocumentResponse;
import com.ims.document.entity.PolicyDocument;
import com.ims.document.enums.PolicyDocumentType;
import com.ims.document.repository.PolicyDocumentRepository;
import com.ims.document.service.PolicyDocumentService;
import com.ims.insurer.dto.request.DocumentVerificationRequest;
import com.ims.insurer.enums.DocumentVerificationDecision;
import com.ims.insurer.enums.DocumentVerificationStatus;
import com.ims.insurer.service.InsurerAuditService;
import com.ims.insurer.validation.InsurerDocumentValidator;
import com.ims.policy.entity.Policy;
import com.ims.policy.repository.PolicyRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PolicyDocumentServiceImpl implements PolicyDocumentService {

    private static final Logger log =
            LoggerFactory.getLogger(PolicyDocumentServiceImpl.class);

    private final PolicyRepository policyRepository;
    private final PolicyDocumentRepository documentRepository;
    private final InsurerDocumentValidator documentValidator;
    private final FileStorageService fileStorageService;
    private final ResourceOwnershipGuard ownershipGuard;
    private final InsurerAuditService auditService;
    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public PolicyDocumentResponse upload(
            Long insurerId,
            Long policyId,
            Long claimId,
            PolicyDocumentType documentType,
            MultipartFile file) {

        Policy policy = findPolicy(insurerId, policyId);

        if (documentType == null) {
            throw new IllegalArgumentException(
                    "Document type is required"
            );
        }

        // A claim attachment must belong to the same policy and insurer.
        if (claimId != null && !claimBelongsToPolicy(
                claimId, policyId, insurerId)) {
            throw new ResourceNotFoundException(
                    "Claim not found under the requested policy"
            );
        }

        String extension =
                documentValidator.validateAndGetExtension(file);

        String contentType =
                documentValidator.getContentType(extension);

        String reference =
                fileStorageService.store(file, extension);

        try {
            PolicyDocument document = new PolicyDocument();

            document.setPolicy(policy);
            document.setClaimId(claimId);
            document.setDocumentType(documentType);
            document.setDocumentReference(reference);
            document.setOriginalFileName(safeFileName(file));
            document.setContentType(contentType);
            document.setFileSize(file.getSize());
            document.setUploadedBy(ownershipGuard.currentUserId());
            document.setVerificationStatus(
                    DocumentVerificationStatus.PENDING
            );
            document.setDeleted(false);

            PolicyDocument saved =
                    documentRepository.save(document);

            auditService.recordAudit(
                    insurerId,
                    "POLICY_DOCUMENT_UPLOADED",
                    "Policy document uploaded. Document ID: " + saved.getId(),
                    null,
                    "policyId=" + policyId
                            + "; claimId=" + claimId
                            + "; documentType=" + documentType,
                    ownershipGuard.currentUserId()
            );

            return toResponse(saved);

        } catch (RuntimeException exception) {
            // Roll back physical storage if persistence or audit fails.
            try {
                fileStorageService.delete(reference);
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    @Override
    public List<PolicyDocumentResponse> getDocuments(
            Long insurerId,
            Long policyId,
            Long claimId) {

        findPolicy(insurerId, policyId);

        List<PolicyDocument> documents = claimId == null
                ? documentRepository
                    .findByPolicy_IdAndDeletedFalseOrderByUploadedAtDesc(
                            policyId)
                : documentRepository
                    .findByPolicy_IdAndClaimIdAndDeletedFalseOrderByUploadedAtDesc(
                            policyId, claimId);

        return documents.stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public PolicyDocumentResponse getDocument(
            Long insurerId,
            Long policyId,
            Long documentId) {

        findPolicy(insurerId, policyId);

        return toResponse(findDocument(policyId, documentId));
    }

    @Override
    public PolicyDocumentDownload download(
            Long insurerId,
            Long policyId,
            Long documentId) {

        findPolicy(insurerId, policyId);

        PolicyDocument document = findDocument(policyId, documentId);

        Resource resource = fileStorageService.loadAsResource(
                document.getDocumentReference()
        );

        return new PolicyDocumentDownload(
                resource,
                document.getOriginalFileName(),
                document.getContentType()
        );
    }

    @Override
    @Transactional
    public PolicyDocumentResponse verify(
            Long insurerId,
            Long policyId,
            Long documentId,
            DocumentVerificationRequest request) {

        findPolicy(insurerId, policyId);

        PolicyDocument document = findDocument(policyId, documentId);

        if (document.getVerificationStatus()
                != DocumentVerificationStatus.PENDING) {
            throw new IllegalArgumentException(
                    "Only pending documents can be verified or rejected"
            );
        }

        if (request.decision() == null) {
            throw new IllegalArgumentException(
                    "Verification decision is required"
            );
        }

        if (request.decision() == DocumentVerificationDecision.REJECTED
                && (request.remarks() == null
                    || request.remarks().isBlank())) {
            throw new IllegalArgumentException(
                    "Remarks are required when rejecting a document"
            );
        }

        String oldStatus = document.getVerificationStatus().name();

        document.setVerificationStatus(
                request.decision() == DocumentVerificationDecision.VERIFIED
                        ? DocumentVerificationStatus.VERIFIED
                        : DocumentVerificationStatus.REJECTED
        );

        document.setVerificationRemarks(request.remarks());
        document.setReviewedAt(Instant.now());

        PolicyDocument updated = documentRepository.save(document);

        auditService.recordAudit(
                insurerId,
                request.decision() == DocumentVerificationDecision.VERIFIED
                        ? "POLICY_DOCUMENT_VERIFIED"
                        : "POLICY_DOCUMENT_REJECTED",
                "Policy document reviewed. Document ID: " + documentId,
                oldStatus,
                updated.getVerificationStatus().name(),
                ownershipGuard.currentUserId()
        );

        return toResponse(updated);
    }

    @Override
    @Transactional
    public void delete(
            Long insurerId,
            Long policyId,
            Long documentId) {

        findPolicy(insurerId, policyId);

        PolicyDocument document = findDocument(policyId, documentId);

        document.setDeleted(true);
        documentRepository.save(document);

        auditService.recordAudit(
                insurerId,
                "POLICY_DOCUMENT_DELETED",
                "Policy document deleted. Document ID: " + documentId,
                document.getDocumentType().name(),
                null,
                ownershipGuard.currentUserId()
        );

        String reference = document.getDocumentReference();

        // Delete the physical file only after the database commit.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            try {
                                fileStorageService.delete(reference);
                            } catch (RuntimeException exception) {
                                log.error(
                                        "Unable to delete policy document file. ID={}",
                                        documentId,
                                        exception
                                );
                            }
                        }
                    }
            );
        } else {
            fileStorageService.delete(reference);
        }
    }

    private Policy findPolicy(Long insurerId, Long policyId) {
        return policyRepository
                .findByIdAndInsurerId(policyId, insurerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Policy not found with ID: " + policyId
                ));
    }

    private PolicyDocument findDocument(
            Long policyId,
            Long documentId) {

        return documentRepository
                .findByIdAndPolicy_IdAndDeletedFalse(
                        documentId, policyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Policy document not found with ID: " + documentId
                ));
    }

    private boolean claimBelongsToPolicy(
            Long claimId,
            Long policyId,
            Long insurerId) {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM claims
                WHERE id = ?
                  AND policy_id = ?
                  AND insurer_id = ?
                """,
                Long.class,
                claimId,
                policyId,
                insurerId
        );

        return count != null && count > 0;
    }

    private String safeFileName(MultipartFile file) {
        String name = file.getOriginalFilename();

        if (name == null || name.isBlank()) {
            return "document";
        }

        String safe = name.replace("\\", "/");
        safe = safe.substring(safe.lastIndexOf('/') + 1);
        safe = safe.replaceAll("[\\p{Cntrl}]", "_");

        if (safe.length() > 255) {
            throw new IllegalArgumentException(
                    "File name cannot exceed 255 characters"
            );
        }

        return safe;
    }

    private PolicyDocumentResponse toResponse(PolicyDocument document) {
        return new PolicyDocumentResponse(
                document.getId(),
                document.getPolicy().getId(),
                document.getClaimId(),
                document.getDocumentType(),
                document.getOriginalFileName(),
                document.getContentType(),
                document.getFileSize(),
                document.getUploadedBy(),
                document.getUploadedAt(),
                document.getVerificationStatus(),
                document.getVerificationRemarks(),
                document.getReviewedAt()
        );
    }
}