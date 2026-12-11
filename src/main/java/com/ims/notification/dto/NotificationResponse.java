package com.ims.notification.dto;

import java.time.Instant;

import com.ims.notification.entity.Notification;
import com.ims.notification.enums.NotificationChannel;
import com.ims.notification.enums.NotificationEventType;
import com.ims.notification.enums.NotificationStatus;

public record NotificationResponse(

    Long id,

    String notificationReference,

    Long insurerId,

    Long customerId,

    Long policyId,

    Long claimId,

    NotificationChannel channel,

    NotificationEventType eventType,

    String recipient,

    String subject,

    NotificationStatus status,

    int retryCount,

    String lastError,

    Instant sentAt,

    Instant createdAt

) {

    public static NotificationResponse from(Notification notification) {

        return new NotificationResponse(
            notification.getId(),
            notification.getNotificationReference(),
            notification.getInsurerId(),
            notification.getCustomerId(),
            notification.getPolicyId(),
            notification.getClaimId(),
            notification.getChannel(),
            notification.getEventType(),
            notification.getRecipient(),
            notification.getSubject(),
            notification.getStatus(),
            notification.getRetryCount(),
            notification.getLastError(),
            notification.getSentAt(),
            notification.getCreatedAt()
        );
    }
}