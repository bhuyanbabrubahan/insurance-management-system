
package com.ims.notification.service;

import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.ims.notification.enums.NotificationStatus;
import com.ims.notification.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationDispatchScheduler {

    private final NotificationRepository repository;

    private final NotificationDeliveryService deliveryService;

    @Value("${ims.notifications.dispatch-enabled:true}")
    private boolean dispatchEnabled;

    @Value("${ims.notifications.max-retries:3}")
    private int maxRetries;

    @Value("${ims.notifications.batch-size:25}")
    private int batchSize;

    @Scheduled(
        fixedDelayString =
            "${ims.notifications.poll-interval-ms:10000}"
    )
    public void dispatchPendingNotifications() {

        if (!dispatchEnabled) {
            return;
        }

        // Recover stale PROCESSING notifications
        repository.recoverStaleNotifications(
            NotificationStatus.PROCESSING,
            NotificationStatus.FAILED,
            Instant.now().minusSeconds(120),
            Instant.now(),
            maxRetries,
            "Notification processing interrupted; retry scheduled"
        );

        // Fetch dispatchable notification IDs
        List<Long> notificationIds =
            repository.findDispatchableIds(
                NotificationStatus.PENDING,
                NotificationStatus.FAILED,
                maxRetries,
                Instant.now(),
                PageRequest.of(0, batchSize)
            );

        for (Long notificationId : notificationIds) {

            try {

                deliveryService.dispatchOne(notificationId);

            } catch (Exception exception) {

                log.error(
                    "Unexpected notification processing error. id={}",
                    notificationId,
                    exception
                );
            }
        }
    }
}
