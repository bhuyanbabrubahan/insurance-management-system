
package com.ims.plan.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ims.plan.entity.PlanAuditLog;

public interface PlanAuditRepository
        extends JpaRepository<PlanAuditLog, Long> {

    @Query("""
        SELECT a
        FROM PlanAuditLog a
        WHERE a.planId = :planId
          AND (
              :action IS NULL
              OR LOWER(a.action) = LOWER(:action)
          )
        """)
    Page<PlanAuditLog> findHistory(
        @Param("planId") Long planId,
        @Param("action") String action,
        Pageable pageable
    );
}
