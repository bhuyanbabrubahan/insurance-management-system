
package com.ims.notification.service;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.ims.notification.entity.Notification;
import com.ims.notification.enums.NotificationChannel;
import com.ims.notification.enums.NotificationStatus;
import com.ims.notification.provider.EmailNotificationProvider;
import com.ims.notification.provider.SmsNotificationProvider;
import com.ims.notification.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationDeliveryService {

    private final NotificationRepository repository;

    private final EmailNotificationProvider emailProvider;

    private final SmsNotificationProvider smsProvider;

    @Value("${ims.notifications.max-retries:3}")
    private int maxRetries;

    public void dispatchOne(Long notificationId) {

        Instant now = Instant.now();

        // Step 1: Atomically claim notification.
        int claimed = repository.claimForProcessing(
            notificationId,
            NotificationStatus.PENDING,
            NotificationStatus.FAILED,
            NotificationStatus.PROCESSING,
            maxRetries,
            now
        );

        if (claimed == 0) {
            return;
        }

        // Step 2: Fetch claimed notification.
        Notification notification = repository
            .findById(notificationId)
            .orElse(null);

        if (notification == null) {
            log.warn(
                "Claimed notification not found. id={}",
                notificationId
            );
            return;
        }

        try {

            // Step 3: Deliver notification.
            NotificationStatus finalStatus;

            if (notification.getChannel() == NotificationChannel.EMAIL) {

                emailProvider.send(
                    notification.getRecipient(),
                    notification.getSubject(),
                    notification.getMessageBody()
                );

                finalStatus = NotificationStatus.SENT;

            } else if (
                    notification.getChannel() == NotificationChannel.SMS) {

                smsProvider.send(
                    notification.getRecipient(),
                    notification.getMessageBody()
                );

                finalStatus = NotificationStatus.MOCKED;

            } else {

                throw new IllegalArgumentException(
                    "Unsupported notification channel"
                );
            }

            // Step 4: Mark notification as delivered.
            repository.markDelivered(
                notificationId,
                finalStatus,
                NotificationStatus.PROCESSING,
                Instant.now()
            );

            log.info(
                "Notification delivered successfully. id={}, status={}",
                notificationId,
                finalStatus
            );

        } catch (Exception exception) {

            // Step 5: Schedule retry.
            int retryCount = notification.getRetryCount() + 1;

            Instant nextAttempt = retryCount < maxRetries
                ? Instant.now().plusSeconds(
                    60L * (1L << Math.min(retryCount - 1, 5))
                )
                : null;

            repository.markFailed(
                notificationId,
                NotificationStatus.FAILED,
                NotificationStatus.PROCESSING,
                retryCount,
                truncate(exception.getMessage(), 1000),
                nextAttempt
            );

            log.error(
                "Notification delivery failed. id={}, retryCount={}",
                notificationId,
                retryCount,
                exception
            );
        }
    }

    private String truncate(String value, int maxLength) {

        if (value == null || value.isBlank()) {
            return "Unknown notification delivery error";
        }

        return value.length() <= maxLength
            ? value
            : value.substring(0, maxLength);
    }
}
