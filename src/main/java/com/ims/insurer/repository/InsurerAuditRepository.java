
package com.ims.insurer.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.insurer.entity.InsurerAuditLog;

public interface InsurerAuditRepository
        extends JpaRepository<InsurerAuditLog, Long> {

    Page<InsurerAuditLog> findByInsurerIdOrderByCreatedAtDesc(
        Long insurerId,
        Pageable pageable
    );

    Page<InsurerAuditLog> findByInsurerIdAndActionOrderByCreatedAtDesc(
        Long insurerId,
        String action,
        Pageable pageable
    );
}
