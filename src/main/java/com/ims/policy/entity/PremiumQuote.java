package com.ims.policy.entity;

import java.math.BigDecimal;
import java.time.Instant;

import com.ims.common.entity.BaseEntity;
import com.ims.customer.entity.Customer;
import com.ims.plan.entity.InsurancePlan;
import com.ims.plan.enums.PremiumFrequency;
import com.ims.policy.enums.QuoteStatus;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "premium_quotes",
    indexes = {
        @Index(name = "idx_quote_customer", columnList = "customer_id"),
        @Index(name = "idx_quote_insurer", columnList = "insurer_id"),
        @Index(name = "idx_quote_status", columnList = "quote_status")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class PremiumQuote extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "quote_number",
            nullable = false, unique = true, length = 40)
    private String quoteNumber;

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

    @Column(name = "tax_rate",
            nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "quote_status", nullable = false, length = 20)
    private QuoteStatus status = QuoteStatus.QUOTED;

    @Column(name = "valid_until", nullable = false)
    private Instant validUntil;
}