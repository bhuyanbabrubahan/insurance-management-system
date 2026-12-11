package com.ims.policy.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.ims.common.entity.BaseEntity;
import com.ims.customer.entity.Customer;
import com.ims.plan.entity.InsurancePlan;
import com.ims.plan.enums.PremiumFrequency;
import com.ims.policy.enums.PolicyStatus;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "policies",
    indexes = {
        @Index(name = "idx_policy_insurer", columnList = "insurer_id"),
        @Index(name = "idx_policy_customer", columnList = "customer_id"),
        @Index(name = "idx_policy_status", columnList = "policy_status")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Policy extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "policy_number",
            nullable = false, unique = true, length = 40)
    private String policyNumber;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quote_id", nullable = false, unique = true)
    private PremiumQuote quote;

    @Column(name = "insurer_id", nullable = false)
    private Long insurerId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private InsurancePlan plan;

    @Column(name = "sum_insured",
            nullable = false, precision = 15, scale = 2)
    private BigDecimal sumInsured;

    @Column(name = "base_premium",
            nullable = false, precision = 15, scale = 2)
    private BigDecimal basePremium;

    @Column(name = "tax_amount",
            nullable = false, precision = 15, scale = 2)
    private BigDecimal taxAmount;

    @Column(name = "applicable_charges",
            nullable = false, precision = 15, scale = 2)
    private BigDecimal applicableCharges;

    @Column(name = "total_premium",
            nullable = false, precision = 15, scale = 2)
    private BigDecimal totalPremium;

    @Enumerated(EnumType.STRING)
    @Column(name = "premium_frequency", nullable = false, length = 30)
    private PremiumFrequency premiumFrequency;
    
    @Column(name = "tax_rate",
            nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate;

    @Column(name = "policy_start_date", nullable = false)
    private LocalDate policyStartDate;

    @Column(name = "policy_end_date", nullable = false)
    private LocalDate policyEndDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "policy_status", nullable = false, length = 30)
    private PolicyStatus status = PolicyStatus.PENDING_PAYMENT;

    @Column(name = "issued_at")
    private Instant issuedAt;
}