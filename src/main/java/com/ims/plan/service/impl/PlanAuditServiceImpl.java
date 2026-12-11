
package com.ims.plan.service.impl;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.plan.entity.PlanAuditLog;
import com.ims.plan.repository.PlanAuditRepository;
import com.ims.plan.service.PlanAuditService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlanAuditServiceImpl implements PlanAuditService {

    private final PlanAuditRepository repository;
    private final ResourceOwnershipGuard ownershipGuard;

    @Override
    @Transactional
    public void record(
            Long planId,
            String action,
            String description,
            String oldValue,
            String newValue) {

        PlanAuditLog audit = new PlanAuditLog();

        audit.setPlanId(planId);
        audit.setAction(action);
        audit.setDescription(description);
        audit.setOldValue(oldValue);
        audit.setNewValue(newValue);
        audit.setPerformedBy(ownershipGuard.currentUserId());

        repository.save(audit);
    }

    @Override
    public Page<PlanAuditLog> history(
            Long planId,
            String action,
            Pageable pageable) {

        String normalizedAction =
            action == null || action.isBlank()
                ? null
                : action.trim();

        return repository.findHistory(
            planId,
            normalizedAction,
            pageable
        );
    }
}
