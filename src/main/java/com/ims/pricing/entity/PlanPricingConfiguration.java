package com.ims.pricing.entity;

import java.math.BigDecimal;

import com.ims.common.entity.BaseEntity;
import com.ims.plan.entity.InsurancePlan;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "plan_pricing_configurations",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_plan_pricing_plan",
        columnNames = "plan_id"
    )
)
@Getter
@Setter
@NoArgsConstructor
public class PlanPricingConfiguration extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private InsurancePlan plan;

    @Column(name = "base_sum_insured",
            nullable = false, precision = 15, scale = 2)
    private BigDecimal baseSumInsured;

    @Column(name = "tax_rate",
            nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate;

    @Column(name = "applicable_charges",
            nullable = false, precision = 15, scale = 2)
    private BigDecimal applicableCharges;
}