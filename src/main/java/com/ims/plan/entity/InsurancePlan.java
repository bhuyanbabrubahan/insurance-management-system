package com.ims.plan.entity;

import java.math.BigDecimal;
import java.time.Instant;

import com.ims.common.entity.BaseEntity;
import com.ims.plan.enums.PlanStatus;
import com.ims.plan.enums.PremiumFrequency;
import com.ims.product.entity.InsuranceProduct;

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
    name = "insurance_plans",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_plan_product_code",
            columnNames = {"product_id", "plan_code"}
        )
    },
    indexes = {
        @Index(name = "idx_plans_product", columnList = "product_id"),
        @Index(name = "idx_plans_status", columnList = "status")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class InsurancePlan extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private InsuranceProduct product;

    @Column(name = "plan_code", nullable = false, length = 50)
    private String planCode;

    @Column(name = "plan_name", nullable = false, length = 150)
    private String planName;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PlanStatus status = PlanStatus.DRAFT;

    @Column(name = "base_premium", nullable = false,
            precision = 15, scale = 2)
    private BigDecimal basePremium = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "premium_frequency", nullable = false, length = 30)
    private PremiumFrequency premiumFrequency = PremiumFrequency.ANNUAL;

    @Column(name = "min_entry_age", nullable = false)
    private Integer minEntryAge = 18;

    @Column(name = "max_entry_age", nullable = false)
    private Integer maxEntryAge = 65;

    @Column(name = "min_sum_insured", nullable = false,
            precision = 15, scale = 2)
    private BigDecimal minSumInsured = BigDecimal.ZERO;

    @Column(name = "max_sum_insured", nullable = false,
            precision = 15, scale = 2)
    private BigDecimal maxSumInsured = BigDecimal.ZERO;

    @Column(name = "eligibility_criteria", length = 2000)
    private String eligibilityCriteria;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "decision_at")
    private Instant decisionAt;

    @Column(name = "decision_remarks", length = 1000)
    private String decisionRemarks;

    @Column(name = "activated_at")
    private Instant activatedAt;
}