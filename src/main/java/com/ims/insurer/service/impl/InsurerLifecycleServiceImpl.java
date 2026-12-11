
package com.ims.insurer.service.impl;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.insurer.dto.request.InsurerStatusChangeRequest;
import com.ims.insurer.dto.response.InsurerLifecycleResponse;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.enums.InsurerStatus;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.insurer.service.InsurerAuditService;
import com.ims.insurer.service.InsurerLifecycleService;

@Service
public class InsurerLifecycleServiceImpl
        implements InsurerLifecycleService {

    private final InsurerRepository insurerRepository;
    private final InsurerAuditService auditService;

    public InsurerLifecycleServiceImpl(
            InsurerRepository insurerRepository,
            InsurerAuditService auditService) {

        this.insurerRepository = insurerRepository;
        this.auditService = auditService;
    }

    // IMS-208: Activate Insurer

    @Override
    @Transactional
    public InsurerLifecycleResponse activateInsurer(Long insurerId) {

        Insurer insurer = getInsurer(insurerId);

        validateCurrentStatus(insurer, InsurerStatus.APPROVED);

        // Capture old status
        String oldStatus = insurer.getStatus().name();

        insurer.setStatus(InsurerStatus.ACTIVE);
        insurer.setStatusRemarks("Insurer activated successfully.");
        insurer.setStatusChangedAt(Instant.now());

        Insurer savedInsurer = insurerRepository.save(insurer);

        // IMS-209: Activation audit
        auditService.recordAudit(
                insurerId,
                "ACTIVATED",
                "Insurer activated successfully",
                oldStatus,
                savedInsurer.getStatus().name(),
                null
        );

        return toResponse(savedInsurer);
    }

    // IMS-208: Suspend Insurer

    @Override
    @Transactional
    public InsurerLifecycleResponse suspendInsurer(
            Long insurerId,
            InsurerStatusChangeRequest request) {

        Insurer insurer = getInsurer(insurerId);

        validateCurrentStatus(insurer, InsurerStatus.ACTIVE);

        String remarks = validateRemarks(request);

        // Capture old status
        String oldStatus = insurer.getStatus().name();

        insurer.setStatus(InsurerStatus.SUSPENDED);
        insurer.setStatusRemarks(remarks);
        insurer.setStatusChangedAt(Instant.now());

        Insurer savedInsurer = insurerRepository.save(insurer);

        // IMS-209: Suspension audit
        auditService.recordAudit(
                insurerId,
                "SUSPENDED",
                "Insurer suspended. Remarks: " + remarks,
                oldStatus,
                savedInsurer.getStatus().name(),
                null
        );

        return toResponse(savedInsurer);
    }

    // IMS-208: Reactivate Insurer

    @Override
    @Transactional
    public InsurerLifecycleResponse reactivateInsurer(
            Long insurerId,
            InsurerStatusChangeRequest request) {

        Insurer insurer = getInsurer(insurerId);

        validateCurrentStatus(insurer, InsurerStatus.SUSPENDED);

        String remarks = validateRemarks(request);

        // Capture old status
        String oldStatus = insurer.getStatus().name();

        insurer.setStatus(InsurerStatus.ACTIVE);
        insurer.setStatusRemarks(remarks);
        insurer.setStatusChangedAt(Instant.now());

        Insurer savedInsurer = insurerRepository.save(insurer);

        // IMS-209: Reactivation audit
        auditService.recordAudit(
                insurerId,
                "REACTIVATED",
                "Insurer reactivated. Remarks: " + remarks,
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

    // Validate Current Status

    private void validateCurrentStatus(
            Insurer insurer,
            InsurerStatus expectedStatus) {

        if (insurer.getStatus() != expectedStatus) {

            throw new IllegalArgumentException(
                "Operation not allowed. Expected status: "
                    + expectedStatus
                    + ", current status: "
                    + insurer.getStatus()
            );
        }
    }

    // Validate Remarks

    private String validateRemarks(
            InsurerStatusChangeRequest request) {

        if (request == null
                || request.remarks() == null
                || request.remarks().isBlank()) {

            throw new IllegalArgumentException(
                "Remarks are required"
            );
        }

        String remarks = request.remarks().trim();

        if (remarks.length() > 1000) {
            throw new IllegalArgumentException(
                "Remarks cannot exceed 1000 characters"
            );
        }

        return remarks;
    }

    // Convert Entity to Response DTO

    private InsurerLifecycleResponse toResponse(Insurer insurer) {

        return new InsurerLifecycleResponse(
            insurer.getId(),
            insurer.getInsurerCode(),
            insurer.getCompanyName(),
            insurer.getStatus(),
            insurer.getStatusRemarks(),
            insurer.getStatusChangedAt()
        );
    }
}
