
package com.ims.plan.entity;

import java.math.BigDecimal;

import com.ims.common.entity.BaseEntity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "plan_coverages",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_plan_coverage_code",
        columnNames = {"plan_id", "coverage_code"}
    ),
    indexes = @Index(
        name = "idx_plan_coverages_plan",
        columnList = "plan_id"
    )
)
@Getter
@Setter
@NoArgsConstructor
public class PlanCoverage extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private InsurancePlan plan;

    @Column(name = "coverage_code", nullable = false, length = 50)
    private String coverageCode;

    @Column(name = "coverage_name", nullable = false, length = 150)
    private String coverageName;

    @Column(length = 2000)
    private String description;

    @Column(name = "coverage_limit", nullable = false, precision = 15, scale = 2)
    private BigDecimal coverageLimit;

    @Column(name = "deductible_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal deductibleAmount = BigDecimal.ZERO;
}
