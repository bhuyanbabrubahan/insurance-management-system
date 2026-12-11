
package com.ims.notification.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import com.ims.notification.entity.Notification;
import com.ims.notification.enums.NotificationChannel;
import com.ims.notification.enums.NotificationStatus;
import com.ims.notification.provider.EmailNotificationProvider;
import com.ims.notification.provider.SmsNotificationProvider;
import com.ims.notification.repository.NotificationRepository;

@ExtendWith(MockitoExtension.class)
class NotificationDeliveryServiceTest {

    @Mock
    private NotificationRepository repository;

    @Mock
    private EmailNotificationProvider emailProvider;

    @Mock
    private SmsNotificationProvider smsProvider;

    @InjectMocks
    private NotificationDeliveryService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "maxRetries", 3);
    }

    @Test
    void successfulEmailShouldBeMarkedSent() {

        Notification notification =
                createNotification(NotificationChannel.EMAIL);

        when(repository.claimForProcessing(
                eq(1L),
                eq(NotificationStatus.PENDING),
                eq(NotificationStatus.FAILED),
                eq(NotificationStatus.PROCESSING),
                eq(3),
                any(Instant.class)
        )).thenReturn(1);

        when(repository.findById(1L))
                .thenReturn(Optional.of(notification));

        service.dispatchOne(1L);

        verify(emailProvider).send(
                "customer@example.com",
                "Policy issued",
                "Your policy is active"
        );

        verify(repository).markDelivered(
                eq(1L),
                eq(NotificationStatus.SENT),
                eq(NotificationStatus.PROCESSING),
                any(Instant.class)
        );
    }

    @Test
    void smsShouldBeMarkedMocked() {

        Notification notification =
                createNotification(NotificationChannel.SMS);

        notification.setRecipient("9876543210");

        when(repository.claimForProcessing(
                eq(1L),
                eq(NotificationStatus.PENDING),
                eq(NotificationStatus.FAILED),
                eq(NotificationStatus.PROCESSING),
                eq(3),
                any(Instant.class)
        )).thenReturn(1);

        when(repository.findById(1L))
                .thenReturn(Optional.of(notification));

        service.dispatchOne(1L);

        verify(smsProvider).send(
                "9876543210",
                "Your policy is active"
        );

        verify(repository).markDelivered(
                eq(1L),
                eq(NotificationStatus.MOCKED),
                eq(NotificationStatus.PROCESSING),
                any(Instant.class)
        );
    }

    @Test
    void failedEmailShouldBeScheduledForRetry() {

        Notification notification =
                createNotification(NotificationChannel.EMAIL);

        when(repository.claimForProcessing(
                eq(1L),
                eq(NotificationStatus.PENDING),
                eq(NotificationStatus.FAILED),
                eq(NotificationStatus.PROCESSING),
                eq(3),
                any(Instant.class)
        )).thenReturn(1);

        when(repository.findById(1L))
                .thenReturn(Optional.of(notification));

        doThrow(new RuntimeException("SMTP unavailable"))
                .when(emailProvider)
                .send(
                        "customer@example.com",
                        "Policy issued",
                        "Your policy is active"
                );

        service.dispatchOne(1L);

        verify(repository).markFailed(
                eq(1L),
                eq(NotificationStatus.FAILED),
                eq(NotificationStatus.PROCESSING),
                eq(1),
                eq("SMTP unavailable"),
                any(Instant.class)
        );
    }

    @Test
    void notificationShouldNotBeProcessedWhenClaimFails() {

        when(repository.claimForProcessing(
                eq(1L),
                eq(NotificationStatus.PENDING),
                eq(NotificationStatus.FAILED),
                eq(NotificationStatus.PROCESSING),
                eq(3),
                any(Instant.class)
        )).thenReturn(0);

        service.dispatchOne(1L);

        verify(repository, never()).findById(1L);

        verify(emailProvider, never()).send(
                anyString(),
                anyString(),
                anyString()
        );
    }

    @Test
    void notificationShouldNotRetryAfterMaximumRetries() {

        Notification notification =
                createNotification(NotificationChannel.EMAIL);

        notification.setStatus(NotificationStatus.FAILED);
        notification.setRetryCount(3);

        when(repository.claimForProcessing(
                eq(1L),
                eq(NotificationStatus.PENDING),
                eq(NotificationStatus.FAILED),
                eq(NotificationStatus.PROCESSING),
                eq(3),
                any(Instant.class)
        )).thenReturn(0);

        service.dispatchOne(1L);

        verify(emailProvider, never()).send(
                anyString(),
                anyString(),
                anyString()
        );

        verify(repository, never()).findById(1L);
    }

    private Notification createNotification(
            NotificationChannel channel) {

        Notification notification = new Notification();

        notification.setId(1L);
        notification.setNotificationReference("NTF-TEST-001");

        notification.setChannel(channel);

        notification.setRecipient("customer@example.com");
        notification.setSubject("Policy issued");
        notification.setMessageBody("Your policy is active");

        notification.setStatus(NotificationStatus.PENDING);
        notification.setRetryCount(0);

        notification.setNextAttemptAt(
                Instant.now().minusSeconds(10)
        );

        return notification;
    }
}
