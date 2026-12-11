package com.ims.insurer.service;

import com.ims.insurer.dto.response.InsurerAuditPageResponse;

public interface InsurerAuditService {

    void recordAudit(
        Long insurerId,
        String action,
        String description,
        String oldValue,
        String newValue,
        Long performedBy
    );

    InsurerAuditPageResponse getAuditHistory(
        Long insurerId,
        String action,
        int page,
        int size
    );
}
