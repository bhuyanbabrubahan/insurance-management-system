package com.ims.product.entity;

import java.time.Instant;
import java.time.LocalDate;

import com.ims.common.entity.BaseEntity;
import com.ims.insurer.entity.Insurer;
import com.ims.product.enums.ProductCategory;
import com.ims.product.enums.ProductStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "insurance_products",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_product_insurer_code",
            columnNames = {"insurer_id", "product_code"}
        )
    },
    indexes = {
        @Index(
            name = "idx_product_insurer",
            columnList = "insurer_id"
        ),
        @Index(
            name = "idx_product_category",
            columnList = "product_category"
        ),
        @Index(
            name = "idx_product_status",
            columnList = "status"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class InsuranceProduct extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "insurer_id",
        nullable = false
    )
    private Insurer insurer;

    @Column(
        name = "product_name",
        nullable = false,
        length = 150
    )
    private String productName;

    @Column(
        name = "product_code",
        nullable = false,
        length = 50
    )
    private String productCode;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "product_category",
        nullable = false,
        length = 30
    )
    private ProductCategory productCategory;

    @Column(
        name = "description",
        length = 2000
    )
    private String description;

    @Column(
        name = "effective_from",
        nullable = false
    )
    private LocalDate effectiveFrom;

    @Column(
        name = "effective_to",
        nullable = false
    )
    private LocalDate effectiveTo;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "status",
        nullable = false,
        length = 30
    )
    private ProductStatus status;
    
    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "decision_at")
    private Instant decisionAt;

    @Column(name = "decision_remarks", length = 1000)
    private String decisionRemarks;
    
    
    @Column(name = "activated_at")
    private Instant activatedAt;

    @Column(name = "deactivated_at")
    private Instant deactivatedAt;
}