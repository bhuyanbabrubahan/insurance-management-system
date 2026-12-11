
package com.ims.insurer.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.insurer.dto.request.InsurerRejectionRequest;
import com.ims.insurer.dto.response.InsurerDecisionResponse;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.entity.InsurerDocument;
import com.ims.insurer.enums.DocumentVerificationStatus;
import com.ims.insurer.enums.InsurerDocumentType;
import com.ims.insurer.enums.InsurerStatus;
import com.ims.insurer.repository.InsurerDocumentRepository;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.insurer.service.InsurerApprovalService;
import com.ims.insurer.service.InsurerAuditService;

@Service
public class InsurerApprovalServiceImpl implements InsurerApprovalService {

    private final InsurerRepository insurerRepository;
    private final InsurerDocumentRepository documentRepository;
    private final InsurerAuditService auditService;

    private static final Set<InsurerDocumentType> REQUIRED_DOCUMENTS =
        Set.of(
            InsurerDocumentType.REGISTRATION_CERTIFICATE,
            InsurerDocumentType.TAX_CERTIFICATE,
            InsurerDocumentType.INSURANCE_LICENSE,
            InsurerDocumentType.COMPLIANCE_CERTIFICATE
        );

    public InsurerApprovalServiceImpl(
            InsurerRepository insurerRepository,
            InsurerDocumentRepository documentRepository,
            InsurerAuditService auditService) {

        this.insurerRepository = insurerRepository;
        this.documentRepository = documentRepository;
        this.auditService = auditService;
    }

    // IMS-207: Approve Insurer

    @Override
    @Transactional
    public InsurerDecisionResponse approveInsurer(Long insurerId) {

        Insurer insurer = getInsurer(insurerId);

        validateDecisionAllowed(insurer);

        // Capture old status before updating
        String oldStatus = insurer.getStatus().name();

        List<InsurerDocument> documents =
            documentRepository.findByInsurerIdOrderByUploadedAtDesc(insurerId);

        validateRequiredDocuments(documents);

        insurer.setStatus(InsurerStatus.APPROVED);
        insurer.setDecisionRemarks(
            "Insurer approved after document verification."
        );
        insurer.setDecisionAt(Instant.now());

        Insurer savedInsurer = insurerRepository.save(insurer);

        // IMS-209: Save approval audit
        auditService.recordAudit(
            insurerId,
            "APPROVED",
            "Insurer approved after document verification",
            oldStatus,
            savedInsurer.getStatus().name(),
            null
        );

        return toResponse(savedInsurer);
    }

    // IMS-207: Reject Insurer

    @Override
    @Transactional
    public InsurerDecisionResponse rejectInsurer(
            Long insurerId,
            InsurerRejectionRequest request) {

        Insurer insurer = getInsurer(insurerId);

        validateDecisionAllowed(insurer);

        if (request == null || request.remarks() == null
                || request.remarks().isBlank()) {

            throw new IllegalArgumentException(
                "Rejection remarks are required"
            );
        }

        // Capture old status before updating
        String oldStatus = insurer.getStatus().name();

        String rejectionRemarks = request.remarks().trim();

        insurer.setStatus(InsurerStatus.REJECTED);
        insurer.setDecisionRemarks(rejectionRemarks);
        insurer.setDecisionAt(Instant.now());

        Insurer savedInsurer = insurerRepository.save(insurer);

        // IMS-209: Save rejection audit
        auditService.recordAudit(
            insurerId,
            "REJECTED",
            "Insurer rejected. Remarks: " + rejectionRemarks,
            oldStatus,
            savedInsurer.getStatus().name(),
            null
        );

        return toResponse(savedInsurer);
    }

    // Find Insurer

    private Insurer getInsurer(Long insurerId) {

        return insurerRepository.findById(insurerId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Insurer not found with id: " + insurerId
            ));
    }

    // Validate Approval / Rejection

    private void validateDecisionAllowed(Insurer insurer) {

        if (insurer.getStatus() != InsurerStatus.PENDING_VERIFICATION
                && insurer.getStatus() != InsurerStatus.UNDER_REVIEW) {

            throw new IllegalArgumentException(
                "Decision is not allowed for insurer status: "
                    + insurer.getStatus()
            );
        }
    }

    // Validate Required Documents

    private void validateRequiredDocuments(
            List<InsurerDocument> documents) {

        Set<InsurerDocumentType> verifiedTypes = documents.stream()
            .filter(document ->
                document.getVerificationStatus()
                    == DocumentVerificationStatus.VERIFIED)
            .map(InsurerDocument::getDocumentType)
            .collect(Collectors.toSet());

        List<String> missingDocuments = REQUIRED_DOCUMENTS.stream()
            .filter(type -> !verifiedTypes.contains(type))
            .map(Enum::name)
            .toList();

        if (!missingDocuments.isEmpty()) {

            throw new IllegalArgumentException(
                "Insurer cannot be approved. Required documents are "
                    + "not verified: " + String.join(", ", missingDocuments)
            );
        }
    }

    // IMS-207: Resubmit Insurer

    @Override
    @Transactional
    public InsurerDecisionResponse resubmitInsurer(Long insurerId) {

        Insurer insurer = getInsurer(insurerId);

        if (insurer.getStatus() != InsurerStatus.REJECTED) {

            throw new IllegalArgumentException(
                "Only rejected insurers can be resubmitted"
            );
        }

        // Capture old status
        String oldStatus = insurer.getStatus().name();

        // Preserve previous rejection remarks and decision timestamp
        insurer.setStatus(InsurerStatus.PENDING_VERIFICATION);

        Insurer savedInsurer = insurerRepository.save(insurer);

        // IMS-209: Save resubmission audit
        auditService.recordAudit(
            insurerId,
            "RESUBMITTED",
            "Rejected insurer resubmitted for verification",
            oldStatus,
            savedInsurer.getStatus().name(),
            null
        );

        return toResponse(savedInsurer);
    }

    // Convert Entity to Response DTO

    private InsurerDecisionResponse toResponse(Insurer insurer) {

        return new InsurerDecisionResponse(
            insurer.getId(),
            insurer.getInsurerCode(),
            insurer.getCompanyName(),
            insurer.getStatus(),
            insurer.getDecisionRemarks(),
            insurer.getDecisionAt()
        );
    }
}
