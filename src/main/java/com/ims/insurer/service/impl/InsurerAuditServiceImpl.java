package com.ims.insurer.service.impl;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.insurer.dto.response.InsurerAuditPageResponse;
import com.ims.insurer.dto.response.InsurerAuditResponse;
import com.ims.insurer.entity.InsurerAuditLog;
import com.ims.insurer.repository.InsurerAuditRepository;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.insurer.service.InsurerAuditService;

@Service
public class InsurerAuditServiceImpl
        implements InsurerAuditService {

    private final InsurerAuditRepository auditRepository;
    private final InsurerRepository insurerRepository;

    public InsurerAuditServiceImpl(
            InsurerAuditRepository auditRepository,
            InsurerRepository insurerRepository) {

        this.auditRepository = auditRepository;
        this.insurerRepository = insurerRepository;
    }

    @Override
    @Transactional
    public void recordAudit(
            Long insurerId,
            String action,
            String description,
            String oldValue,
            String newValue,
            Long performedBy) {

        InsurerAuditLog audit = new InsurerAuditLog();

        audit.setInsurerId(insurerId);
        audit.setAction(action);
        audit.setDescription(description);
        audit.setOldValue(oldValue);
        audit.setNewValue(newValue);
        audit.setPerformedBy(performedBy);

        auditRepository.save(audit);
    }

    @Override
    @Transactional(readOnly = true)
    public InsurerAuditPageResponse getAuditHistory(
            Long insurerId,
            String action,
            int page,
            int size) {

        if (!insurerRepository.existsById(insurerId)) {
            throw new ResourceNotFoundException(
                "Insurer not found with id: " + insurerId
            );
        }

        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                "Invalid pagination parameters"
            );
        }

        Pageable pageable = PageRequest.of(
            page,
            size,
            Sort.by(
                Sort.Direction.DESC,
                "createdAt"
            )
        );

        Page<InsurerAuditLog> auditPage;

        if (action == null || action.isBlank()) {
            auditPage =
                auditRepository
                    .findByInsurerIdOrderByCreatedAtDesc(
                        insurerId,
                        pageable
                    );
        } else {
            auditPage =
                auditRepository
                    .findByInsurerIdAndActionOrderByCreatedAtDesc(
                        insurerId,
                        action.trim().toUpperCase(),
                        pageable
                    );
        }

        List<InsurerAuditResponse> content =
            auditPage.getContent()
                .stream()
                .map(this::toResponse)
                .toList();

        return new InsurerAuditPageResponse(
            content,
            auditPage.getNumber(),
            auditPage.getSize(),
            auditPage.getTotalElements(),
            auditPage.getTotalPages(),
            auditPage.isLast()
        );
    }

    private InsurerAuditResponse toResponse(
            InsurerAuditLog audit) {

        return new InsurerAuditResponse(
            audit.getId(),
            audit.getInsurerId(),
            audit.getAction(),
            audit.getDescription(),
            audit.getOldValue(),
            audit.getNewValue(),
            audit.getPerformedBy(),
            audit.getCreatedAt()
        );
    }
}
