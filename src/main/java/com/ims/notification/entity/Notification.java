package com.ims.notification.entity;

import java.time.Instant;

import com.ims.common.entity.BaseEntity;
import com.ims.notification.enums.NotificationChannel;
import com.ims.notification.enums.NotificationEventType;
import com.ims.notification.enums.NotificationStatus;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "notifications",
    indexes = {
        @Index(
            name = "idx_notification_dispatch",
            columnList = "delivery_status, next_attempt_at, created_at"
        ),
        @Index(
            name = "idx_notification_customer",
            columnList = "customer_id, created_at"
        ),
        @Index(
            name = "idx_notification_insurer",
            columnList = "insurer_id, created_at"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class Notification extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
        name = "notification_reference",
        nullable = false,
        unique = true,
        length = 40
    )
    private String notificationReference;

    @Column(name = "insurer_id", nullable = false)
    private Long insurerId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "policy_id")
    private Long policyId;

    @Column(name = "claim_id")
    private Long claimId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private NotificationChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 40)
    private NotificationEventType eventType;

    @Column(nullable = false, length = 254)
    private String recipient;

    @Column(length = 200)
    private String subject;
    
    @Column(name = "processing_started_at")
    private Instant processingStartedAt;

    @Column(name = "message_body", nullable = false,
            columnDefinition = "TEXT")
    private String messageBody;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 20)
    private NotificationStatus status = NotificationStatus.PENDING;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "sent_at")
    private Instant sentAt;
}