package com.ims.payment.entity;

import java.math.BigDecimal;
import java.time.Instant;

import com.ims.common.entity.BaseEntity;
import com.ims.payment.enums.PaymentMethod;
import com.ims.payment.enums.PaymentStatus;
import com.ims.policy.entity.Policy;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "payments",
    indexes = {
        @Index(name = "idx_payment_policy", columnList = "policy_id"),
        @Index(name = "idx_payment_insurer", columnList = "insurer_id"),
        @Index(name = "idx_payment_status", columnList = "payment_status")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Payment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_reference",
            nullable = false, unique = true, length = 40)
    private String paymentReference;

    @Column(name = "receipt_number", unique = true, length = 40)
    private String receiptNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "policy_id", nullable = false)
    private Policy policy;

    @Column(name = "insurer_id", nullable = false)
    private Long insurerId;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "provider_reference", length = 100)
    private String providerReference;

    @Column(name = "failure_reason", length = 1000)
    private String failureReason;

    @Column(name = "initiated_at", nullable = false)
    private Instant initiatedAt;

    @Column(name = "paid_at")
    private Instant paidAt;
}