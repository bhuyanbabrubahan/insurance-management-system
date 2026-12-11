
package com.ims.renewal.entity;

import java.time.Instant;
import java.time.LocalDate;

import com.ims.common.entity.BaseEntity;
import com.ims.policy.entity.Policy;
import com.ims.renewal.enums.PolicyRenewalStatus;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "policy_renewals",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_policy_renewal_number",
            columnNames = {"old_policy_id", "renewal_number"}
        ),
        @UniqueConstraint(
            name = "uk_policy_renewal_quote",
            columnNames = "quote_id"
        ),
        @UniqueConstraint(
            name = "uk_policy_renewed_policy",
            columnNames = "renewed_policy_id"
        )
    },
    indexes = {
        @Index(name = "idx_renewal_status", columnList = "renewal_status"),
        @Index(name = "idx_renewal_old_policy", columnList = "old_policy_id"),
        @Index(name = "idx_renewal_requested_at", columnList = "requested_at")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class PolicyRenewal extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "old_policy_id", nullable = false)
    private Policy oldPolicy;

    @Column(name = "quote_id", nullable = false)
    private Long quoteId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "renewed_policy_id")
    private Policy renewedPolicy;

    @Column(name = "renewal_number", nullable = false)
    private Integer renewalNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "renewal_status", nullable = false, length = 30)
    private PolicyRenewalStatus status =
            PolicyRenewalStatus.REQUESTED;

    @Column(name = "eligible_from", nullable = false)
    private LocalDate eligibleFrom;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "completed_at")
    private Instant completedAt;
}
