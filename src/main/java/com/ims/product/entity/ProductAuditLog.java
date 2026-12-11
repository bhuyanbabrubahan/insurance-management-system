package com.ims.product.entity;

import com.ims.common.entity.BaseEntity;
import com.ims.product.enums.ProductAuditAction;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "product_audit_logs",
    indexes = {
        @Index(
            name = "idx_product_audit_product_created",
            columnList = "product_id, created_at"
        ),
        @Index(
            name = "idx_product_audit_insurer",
            columnList = "insurer_id"
        ),
        @Index(
            name = "idx_product_audit_action",
            columnList = "action"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class ProductAuditLog extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "insurer_id", nullable = false)
    private Long insurerId;

    @Column(name = "actor_id")
    private Long actorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 50)
    private ProductAuditAction action;

    @Column(name = "details", length = 1000)
    private String details;

    @Column(name = "old_values", columnDefinition = "TEXT")
    private String oldValues;

    @Column(name = "new_values", columnDefinition = "TEXT")
    private String newValues;
}