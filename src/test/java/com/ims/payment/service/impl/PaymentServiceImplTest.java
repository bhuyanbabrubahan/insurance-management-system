
package com.ims.payment.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.notification.service.NotificationService;
import com.ims.payment.entity.Payment;
import com.ims.payment.enums.PaymentMethod;
import com.ims.payment.enums.PaymentStatus;
import com.ims.payment.repository.PaymentRepository;
import com.ims.policy.entity.Policy;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.repository.PolicyRepository;
import com.ims.renewal.service.PolicyRenewalService;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PolicyRepository policyRepository;

    @Mock
    private ResourceOwnershipGuard ownershipGuard;

    @Mock
    private PolicyRenewalService policyRenewalService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private PaymentServiceImpl service;

    @Test
    void successfulSettlementShouldActivatePolicy() {

        Policy policy = new Policy();
        policy.setId(10L);
        policy.setPolicyNumber("POL-123456789ABC");
        policy.setStatus(PolicyStatus.PENDING_PAYMENT);

        Payment payment = new Payment();
        payment.setId(20L);
        payment.setPaymentReference("PAY-123456789ABC");
        payment.setPolicy(policy);
        payment.setInsurerId(1L);
        payment.setAmount(new BigDecimal("12050.00"));
        payment.setPaymentMethod(PaymentMethod.UPI);
        payment.setStatus(PaymentStatus.PENDING);

        when(ownershipGuard.isSuperAdmin()).thenReturn(true);

        when(paymentRepository.findById(20L))
            .thenReturn(Optional.of(payment));

        when(paymentRepository.save(any(Payment.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        when(policyRepository.save(any(Policy.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.settle(
            20L,
            new com.ims.payment.dto.PaymentSettlementRequest(
                PaymentStatus.SUCCESS,
                "GATEWAY-TXN-123",
                null
            )
        );

        assertEquals(PaymentStatus.SUCCESS, response.status());
        assertNotNull(response.receiptNumber());
        assertEquals(PolicyStatus.ACTIVE, policy.getStatus());
        assertNotNull(policy.getIssuedAt());

        verify(policyRepository).save(policy);
        verify(paymentRepository).save(payment);

        // Notification verification
        verify(notificationService).notifyPaymentSuccess(payment);
        verify(notificationService).notifyPolicyIssued(policy);
    }
}
