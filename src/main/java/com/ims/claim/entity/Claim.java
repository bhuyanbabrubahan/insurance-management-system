
package com.ims.claim.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.ims.claim.enums.ClaimStatus;
import com.ims.common.entity.BaseEntity;
import com.ims.policy.entity.Policy;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "claims",
    indexes = {
        @Index(
            name = "idx_claim_policy",
            columnList = "policy_id"
        ),
        @Index(
            name = "idx_claim_insurer_status",
            columnList = "insurer_id, claim_status"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Claim extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
        name = "claim_number",
        nullable = false,
        unique = true,
        length = 40
    )
    private String claimNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "policy_id", nullable = false)
    private Policy policy;

    @Column(name = "insurer_id", nullable = false)
    private Long insurerId;

    @Column(name = "claim_type", nullable = false, length = 50)
    private String claimType;

    @Column(name = "description", nullable = false, length = 2000)
    private String description;

    @Column(name = "incident_date", nullable = false)
    private LocalDate incidentDate;

    @Column(
        name = "claimed_amount",
        nullable = false,
        precision = 15,
        scale = 2
    )
    private BigDecimal claimedAmount;

    @Column(
        name = "approved_amount",
        precision = 15,
        scale = 2
    )
    private BigDecimal approvedAmount;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "claim_status",
        nullable = false,
        length = 30
    )
    private ClaimStatus status = ClaimStatus.SUBMITTED;

    @Column(name = "review_started_at")
    private Instant reviewStartedAt;

    @Column(name = "decision_at")
    private Instant decisionAt;

    @Column(name = "reviewed_by")
    private Long reviewedBy;

    @Column(name = "review_remarks", length = 1000)
    private String reviewRemarks;

    @Column(name = "settlement_reference", length = 100)
    private String settlementReference;

    @Column(name = "settled_at")
    private Instant settledAt;

    @Column(name = "settled_by")
    private Long settledBy;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
