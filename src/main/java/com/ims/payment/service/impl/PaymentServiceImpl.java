package com.ims.payment.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.notification.service.NotificationService;
import com.ims.payment.dto.PaymentInitiateRequest;
import com.ims.payment.dto.PaymentReceiptResponse;
import com.ims.payment.dto.PaymentResponse;
import com.ims.payment.dto.PaymentSettlementRequest;
import com.ims.payment.entity.Payment;
import com.ims.payment.enums.PaymentStatus;
import com.ims.payment.repository.PaymentRepository;
import com.ims.payment.service.PaymentService;
import com.ims.policy.entity.Policy;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.repository.PolicyRepository;
import com.ims.renewal.service.PolicyRenewalService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;

    private final PolicyRepository policyRepository;
    private final NotificationService notificationService;
    private final ResourceOwnershipGuard ownershipGuard;
    private final PolicyRenewalService policyRenewalService;

    // ------------------------------------------------
    // INITIATE PAYMENT
    // ------------------------------------------------

    @Override
    @Transactional
    public PaymentResponse initiate(PaymentInitiateRequest request) {

        Policy policy = findAccessiblePolicy(request.policyId());

        if (policy.getStatus() != PolicyStatus.PENDING_PAYMENT) {
            throw new IllegalArgumentException(
                "Payment can only be initiated for a policy awaiting payment"
            );
        }

        boolean pendingPaymentExists =
            paymentRepository.existsByPolicy_IdAndStatus(
                policy.getId(),
                PaymentStatus.PENDING
            );

        if (pendingPaymentExists) {
            throw new IllegalArgumentException(
                "A pending payment already exists for this policy"
            );
        }

        Payment payment = new Payment();

        payment.setPaymentReference(generateReference("PAY"));
        payment.setPolicy(policy);
        payment.setInsurerId(policy.getInsurerId());
        payment.setAmount(policy.getTotalPremium());
        payment.setPaymentMethod(request.paymentMethod());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setInitiatedAt(Instant.now());

        Payment saved = paymentRepository.save(payment);

        return toResponse(saved);
    }

    // ------------------------------------------------
    // RECORD SETTLEMENT RESULT
    // ------------------------------------------------

    @Override
    @Transactional
    public PaymentResponse settle(
            Long paymentId,
            PaymentSettlementRequest request) {

        if (!ownershipGuard.isSuperAdmin()) {
            throw new AccessDeniedException(
                "Only Super Admin can record payment settlement"
            );
        }

        Payment payment = paymentRepository.findById(paymentId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Payment not found with ID: " + paymentId
                )
            );

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalArgumentException(
                "Only PENDING payments can be settled"
            );
        }

        if (request.status() == null
                || request.status() == PaymentStatus.PENDING) {

            throw new IllegalArgumentException(
                "Settlement status must be SUCCESS or FAILED"
            );
        }

        if (request.status() == PaymentStatus.FAILED
                && (request.failureReason() == null
                    || request.failureReason().isBlank())) {

            throw new IllegalArgumentException(
                "Failure reason is required for a failed payment"
            );
        }

        payment.setProviderReference(
            trimToNull(request.providerReference())
        );

        if (request.status() == PaymentStatus.SUCCESS) {

            Policy policy = payment.getPolicy();

            if (policy.getStatus() != PolicyStatus.PENDING_PAYMENT) {
                throw new IllegalArgumentException(
                    "Policy is not awaiting payment"
                );
            }

            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(Instant.now());
            payment.setReceiptNumber(generateReference("RCT"));
            payment.setFailureReason(null);

            // Successful settlement activates the policy.
            policy.setStatus(PolicyStatus.ACTIVE);
            policy.setIssuedAt(Instant.now());

            policyRepository.save(policy);
            
         // Complete renewal after successful payment, if applicable.
            policyRenewalService.completeRenewalAfterPayment(
                policy.getId()
            );

        } else {

            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(
                request.failureReason().trim()
            );
        }

        Payment saved = paymentRepository.save(payment);

        if (saved.getStatus() == PaymentStatus.SUCCESS) {

            // Payment confirmation
            notificationService.notifyPaymentSuccess(saved);

            // Policy issuance confirmation
            notificationService.notifyPolicyIssued(
                saved.getPolicy()
            );

        } else if (saved.getStatus() == PaymentStatus.FAILED) {

            notificationService.notifyPaymentFailed(saved);
        }

        return toResponse(saved);
    }

    // ------------------------------------------------
    // GET PAYMENT
    // ------------------------------------------------

    @Override
    public PaymentResponse getById(Long paymentId) {

        Payment payment;

        if (ownershipGuard.isSuperAdmin()) {

            payment = paymentRepository.findById(paymentId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Payment not found with ID: " + paymentId
                    )
                );

        } else {

            payment = paymentRepository
                .findByIdAndInsurerId(
                    paymentId,
                    ownershipGuard.currentInsurerId()
                )
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Payment not found with ID: " + paymentId
                    )
                );
        }

        return toResponse(payment);
    }

    // ------------------------------------------------
    // PAYMENT HISTORY BY POLICY
    // ------------------------------------------------

    @Override
    public List<PaymentResponse> getPolicyPaymentHistory(Long policyId) {

        Policy policy = findAccessiblePolicy(policyId);

        return paymentRepository
            .findAllByPolicy_IdAndInsurerIdOrderByInitiatedAtDesc(
                policy.getId(),
                policy.getInsurerId()
            )
            .stream()
            .map(this::toResponse)
            .toList();
    }

    // ------------------------------------------------
    // RECEIPT
    // ------------------------------------------------

    @Override
    public PaymentReceiptResponse getReceipt(Long paymentId) {

        Payment payment = getAccessiblePayment(paymentId);

        if (payment.getStatus() != PaymentStatus.SUCCESS
                || payment.getReceiptNumber() == null) {

            throw new IllegalArgumentException(
                "Receipt is available only for successful payments"
            );
        }

        return new PaymentReceiptResponse(
            payment.getReceiptNumber(),
            payment.getPaymentReference(),
            payment.getPolicy().getPolicyNumber(),
            payment.getPolicy().getCustomer().getId(),
            payment.getAmount(),
            payment.getPaymentMethod().name(),
            payment.getPaidAt(),
            payment.getStatus().name()
        );
    }

    // ------------------------------------------------
    // ACCESS HELPERS
    // ------------------------------------------------

    private Policy findAccessiblePolicy(Long policyId) {

        if (ownershipGuard.isSuperAdmin()) {

            return policyRepository.findById(policyId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Policy not found with ID: " + policyId
                    )
                );
        }

        return policyRepository
            .findByIdAndInsurerId(
                policyId,
                ownershipGuard.currentInsurerId()
            )
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Policy not found with ID: " + policyId
                )
            );
    }

    private Payment getAccessiblePayment(Long paymentId) {

        if (ownershipGuard.isSuperAdmin()) {

            return paymentRepository.findById(paymentId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Payment not found with ID: " + paymentId
                    )
                );
        }

        return paymentRepository
            .findByIdAndInsurerId(
                paymentId,
                ownershipGuard.currentInsurerId()
            )
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Payment not found with ID: " + paymentId
                )
            );
    }

    // ------------------------------------------------
    // HELPERS
    // ------------------------------------------------

    private String generateReference(String prefix) {

        return prefix + "-"
            + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase(Locale.ROOT);
    }

    private String trimToNull(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private PaymentResponse toResponse(Payment payment) {

        return new PaymentResponse(
            payment.getId(),
            payment.getPaymentReference(),
            payment.getReceiptNumber(),

            payment.getPolicy().getId(),
            payment.getPolicy().getPolicyNumber(),

            payment.getInsurerId(),

            payment.getAmount(),
            payment.getPaymentMethod(),
            payment.getStatus(),

            payment.getProviderReference(),
            payment.getFailureReason(),

            payment.getInitiatedAt(),
            payment.getPaidAt()
        );
    }
}