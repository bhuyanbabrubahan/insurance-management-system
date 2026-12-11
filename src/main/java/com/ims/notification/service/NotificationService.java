package com.ims.notification.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.claim.entity.Claim;
import com.ims.customer.entity.Customer;
import com.ims.notification.entity.Notification;
import com.ims.notification.enums.NotificationChannel;
import com.ims.notification.enums.NotificationStatus;
import com.ims.notification.repository.NotificationRepository;
import com.ims.payment.entity.Payment;
import com.ims.policy.entity.Policy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository repository;

    private final NotificationMessageFactory messageFactory;

    @Transactional
    public void notifyPolicyIssued(Policy policy) {

        var message = messageFactory.policyIssued(policy);

        enqueue(
            policy.getCustomer(),
            policy.getInsurerId(),
            policy.getId(),
            null,
            message
        );
    }

    @Transactional
    public void notifyPaymentSuccess(Payment payment) {

        var message = messageFactory.paymentSuccess(payment);

        enqueue(
            payment.getPolicy().getCustomer(),
            payment.getInsurerId(),
            payment.getPolicy().getId(),
            null,
            message
        );
    }

    @Transactional
    public void notifyPaymentFailed(Payment payment) {

        var message = messageFactory.paymentFailed(payment);

        enqueue(
            payment.getPolicy().getCustomer(),
            payment.getInsurerId(),
            payment.getPolicy().getId(),
            null,
            message
        );
    }

    @Transactional
    public void notifyClaimSubmitted(Claim claim) {

        var message = messageFactory.claimSubmitted(claim);

        enqueue(
            claim.getPolicy().getCustomer(),
            claim.getInsurerId(),
            claim.getPolicy().getId(),
            claim.getId(),
            message
        );
    }

    @Transactional
    public void notifyClaimDecision(Claim claim) {

        var message = messageFactory.claimDecision(claim);

        enqueue(
            claim.getPolicy().getCustomer(),
            claim.getInsurerId(),
            claim.getPolicy().getId(),
            claim.getId(),
            message
        );
    }

    @Transactional
    public void notifyClaimSettled(Claim claim) {

        var message = messageFactory.claimSettled(claim);

        enqueue(
            claim.getPolicy().getCustomer(),
            claim.getInsurerId(),
            claim.getPolicy().getId(),
            claim.getId(),
            message
        );
    }

    private void enqueue(
            Customer customer,
            Long insurerId,
            Long policyId,
            Long claimId,
            NotificationMessageFactory.NotificationMessage message) {

        if (customer == null) {
            log.warn(
                "Notification skipped because customer is missing. event={}",
                message.eventType()
            );
            return;
        }

        save(
            customer,
            insurerId,
            policyId,
            claimId,
            NotificationChannel.EMAIL,
            customer.getEmail(),
            message.subject(),
            message
        );

        save(
            customer,
            insurerId,
            policyId,
            claimId,
            NotificationChannel.SMS,
            customer.getPhone(),
            null,
            message
        );
    }

    private void save(
            Customer customer,
            Long insurerId,
            Long policyId,
            Long claimId,
            NotificationChannel channel,
            String recipient,
            String subject,
            NotificationMessageFactory.NotificationMessage message) {

        if (recipient == null || recipient.isBlank()) {
            log.warn(
                "{} recipient missing for customerId={}",
                channel,
                customer.getId()
            );
            return;
        }

        Notification notification = new Notification();

        notification.setNotificationReference(
            "NTF-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 16)
                .toUpperCase()
        );

        notification.setInsurerId(insurerId);
        notification.setCustomerId(customer.getId());

        notification.setPolicyId(policyId);
        notification.setClaimId(claimId);

        notification.setChannel(channel);
        notification.setEventType(message.eventType());

        notification.setRecipient(recipient);
        notification.setSubject(subject);
        notification.setMessageBody(message.body());

        notification.setStatus(NotificationStatus.PENDING);
        notification.setRetryCount(0);
        notification.setNextAttemptAt(Instant.now());

        repository.save(notification);
    }

    @Transactional(readOnly = true)
    public Page<Notification> getHistory(
            Long insurerId,
            Pageable pageable) {

        if (insurerId == null) {
            return repository.findAll(pageable);
        }

        return repository.findAllByInsurerId(
            insurerId,
            pageable
        );
    }
}