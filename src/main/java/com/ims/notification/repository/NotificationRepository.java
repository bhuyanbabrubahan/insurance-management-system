package com.ims.notification.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ims.notification.entity.Notification;
import com.ims.notification.enums.NotificationStatus;

import jakarta.transaction.Transactional;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    Page<Notification> findAllByInsurerId(
        Long insurerId,
        Pageable pageable
    );

    @Query("""
        SELECT n.id
        FROM Notification n
        WHERE (
            n.status = :pending
            OR (
                n.status = :failed
                AND n.retryCount < :maxRetries
            )
        )
        AND (
            n.nextAttemptAt IS NULL
            OR n.nextAttemptAt <= :now
        )
        ORDER BY n.createdAt ASC
    """)
    List<Long> findDispatchableIds(
        @Param("pending") NotificationStatus pending,
        @Param("failed") NotificationStatus failed,
        @Param("maxRetries") int maxRetries,
        @Param("now") Instant now,
        Pageable pageable
    );

    @Modifying
    @Transactional
    @Query("""
        UPDATE Notification n
        SET n.status = :processing,
            n.processingStartedAt = :now
        WHERE n.id = :id
          AND (
              n.status = :pending
              OR (
                  n.status = :failed
                  AND n.retryCount < :maxRetries
              )
          )
          AND (
              n.nextAttemptAt IS NULL
              OR n.nextAttemptAt <= :now
          )
    """)
    int claimForProcessing(
        @Param("id") Long id,
        @Param("pending") NotificationStatus pending,
        @Param("failed") NotificationStatus failed,
        @Param("processing") NotificationStatus processing,
        @Param("maxRetries") int maxRetries,
        @Param("now") Instant now
    );

    @Modifying
    @Transactional
    @Query("""
        UPDATE Notification n
        SET n.status = :status,
            n.sentAt = :now,
            n.lastError = NULL,
            n.nextAttemptAt = NULL,
            n.processingStartedAt = NULL
        WHERE n.id = :id
          AND n.status = :processing
    """)
    int markDelivered(
        @Param("id") Long id,
        @Param("status") NotificationStatus status,
        @Param("processing") NotificationStatus processing,
        @Param("now") Instant now
    );

    @Modifying
    @Transactional
    @Query("""
        UPDATE Notification n
        SET n.status = :failed,
            n.retryCount = :retryCount,
            n.lastError = :error,
            n.nextAttemptAt = :nextAttempt,
            n.processingStartedAt = NULL
        WHERE n.id = :id
          AND n.status = :processing
    """)
    int markFailed(
        @Param("id") Long id,
        @Param("failed") NotificationStatus failed,
        @Param("processing") NotificationStatus processing,
        @Param("retryCount") int retryCount,
        @Param("error") String error,
        @Param("nextAttempt") Instant nextAttempt
    );
    
    @Modifying
    @Transactional
    @Query("""
        UPDATE Notification n
        SET n.status = :failed,
            n.retryCount = n.retryCount + 1,
            n.lastError = :error,
            n.nextAttemptAt = :now,
            n.processingStartedAt = NULL
        WHERE n.status = :processing
          AND n.processingStartedAt < :staleBefore
          AND n.retryCount < :maxRetries
    """)
    int recoverStaleNotifications(
        @Param("processing") NotificationStatus processing,
        @Param("failed") NotificationStatus failed,
        @Param("staleBefore") Instant staleBefore,
        @Param("now") Instant now,
        @Param("maxRetries") int maxRetries,
        @Param("error") String error
    );
}