
package com.ims.plan.entity;

import com.ims.common.entity.BaseEntity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "plan_exclusions",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_coverage_exclusion_code",
        columnNames = {"coverage_id", "exclusion_code"}
    ),
    indexes = @Index(
        name = "idx_plan_exclusions_coverage",
        columnList = "coverage_id"
    )
)
@Getter
@Setter
@NoArgsConstructor
public class PlanExclusion extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coverage_id", nullable = false)
    private PlanCoverage coverage;

    @Column(name = "exclusion_code", nullable = false, length = 50)
    private String exclusionCode;

    @Column(name = "exclusion_name", nullable = false, length = 150)
    private String exclusionName;

    @Column(length = 2000)
    private String description;
}
