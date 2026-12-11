
package com.ims.plan.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.ims.plan.entity.PlanAuditLog;

public interface PlanAuditService {

    void record(
        Long planId,
        String action,
        String description,
        String oldValue,
        String newValue
    );

    Page<PlanAuditLog> history(
        Long planId,
        String action,
        Pageable pageable
    );
}
