package com.ims.product.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.ims.product.entity.ProductAuditLog;
import com.ims.product.enums.ProductAuditAction;

public interface ProductAuditLogRepository
        extends JpaRepository<ProductAuditLog, Long> {

    Page<ProductAuditLog> findByProductId(
            Long productId,
            Pageable pageable
    );

    Page<ProductAuditLog> findByProductIdAndAction(
            Long productId,
            ProductAuditAction action,
            Pageable pageable
    );
}