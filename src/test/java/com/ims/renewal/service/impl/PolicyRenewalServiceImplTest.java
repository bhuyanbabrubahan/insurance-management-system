
package com.ims.renewal.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.customer.entity.Customer;
import com.ims.plan.entity.InsurancePlan;
import com.ims.policy.entity.Policy;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.repository.PolicyRepository;
import com.ims.policy.service.PolicyService;
import com.ims.pricing.dto.PremiumCalculationRequest;
import com.ims.pricing.dto.PremiumQuoteResponse;
import com.ims.pricing.service.PremiumCalculationService;
import com.ims.renewal.entity.PolicyRenewal;
import com.ims.renewal.enums.PolicyRenewalStatus;
import com.ims.renewal.repository.PolicyRenewalRepository;

@ExtendWith(MockitoExtension.class)
class PolicyRenewalServiceImplTest {

    @Mock
    private PolicyRepository policyRepository;

    @Mock
    private PolicyRenewalRepository renewalRepository;

    @Mock
    private PremiumCalculationService premiumCalculationService;

    @Mock
    private PolicyService policyService;

    @Mock
    private ResourceOwnershipGuard ownershipGuard;

    private PolicyRenewalServiceImpl service;

    private Policy policy;

    @BeforeEach
    void setUp() {

        Clock fixedClock = Clock.fixed(
            Instant.parse("2026-12-11T06:00:00Z"),
            ZoneId.of("Asia/Kolkata")
        );

        service = new PolicyRenewalServiceImpl(
            policyRepository,
            renewalRepository,
            premiumCalculationService,
            policyService,
            ownershipGuard,
            fixedClock
        );

        Customer customer = mock(Customer.class);
        InsurancePlan plan = mock(InsurancePlan.class);

        policy = new Policy();

        policy.setId(1L);
        policy.setPolicyNumber("POL-TEST-001");
        policy.setInsurerId(100L);
        policy.setCustomer(customer);
        policy.setPlan(plan);
        policy.setSumInsured(new BigDecimal("500000.00"));
        policy.setPolicyStartDate(LocalDate.of(2026, 1, 15));
        policy.setPolicyEndDate(LocalDate.of(2027, 1, 15));
        policy.setStatus(PolicyStatus.ACTIVE);

        // These stubbings are used by all four test cases.
        when(ownershipGuard.isSuperAdmin())
            .thenReturn(true);

        when(policyRepository.findById(1L))
            .thenReturn(Optional.of(policy));
    }

    @Test
    void checkEligibility_shouldReturnEligibleWithinRenewalWindow() {

        var response = service.checkEligibility(1L);

        assertTrue(response.eligible());
        assertEquals(1L, response.policyId());

        assertEquals(
            LocalDate.of(2026, 11, 16),
            response.eligibleFrom()
        );

        assertEquals(
            LocalDate.of(2027, 1, 15),
            response.eligibleUntil()
        );
    }

    @Test
    void checkEligibility_shouldRejectPolicyBeforeRenewalWindow() {

        policy.setPolicyEndDate(
            LocalDate.of(2027, 5, 1)
        );

        var response = service.checkEligibility(1L);

        assertFalse(response.eligible());

        assertEquals(
            "Renewal window has not started yet",
            response.reason()
        );
    }

    @Test
    void checkEligibility_shouldRejectNonActivePolicy() {

        policy.setStatus(PolicyStatus.EXPIRED);

        var response = service.checkEligibility(1L);

        assertFalse(response.eligible());

        assertEquals(
            "Only active policies can be renewed",
            response.reason()
        );
    }

    @Test
    void createRenewalQuote_shouldSaveRenewalRequest() {

        // These mocks are only needed by this test.
        when(policy.getCustomer().getId())
            .thenReturn(10L);

        when(policy.getPlan().getId())
            .thenReturn(20L);

        when(renewalRepository.existsByOldPolicy_IdAndStatusIn(
            eq(1L), anyList()
        )).thenReturn(false);

        when(renewalRepository.countByOldPolicy_Id(1L))
            .thenReturn(0L);

        PremiumQuoteResponse quote =
            new PremiumQuoteResponse(
                99L,
                "Q-TEST-001",
                100L,
                10L,
                20L,
                new BigDecimal("500000.00"),
                new BigDecimal("10000.00"),
                new BigDecimal("18.00"),
                new BigDecimal("1800.00"),
                new BigDecimal("250.00"),
                new BigDecimal("12050.00"),
                null,
                null,
                Instant.parse("2026-12-11T06:30:00Z")
            );

        when(premiumCalculationService.calculate(
            any(PremiumCalculationRequest.class)
        )).thenReturn(quote);

        when(renewalRepository.save(any(PolicyRenewal.class)))
            .thenAnswer(invocation -> {
                PolicyRenewal renewal =
                    invocation.getArgument(0);

                renewal.setId(50L);

                return renewal;
            });

        var response = service.createRenewalQuote(1L);

        assertEquals(50L, response.id());
        assertEquals(1L, response.oldPolicyId());
        assertEquals(99L, response.quoteId());
        assertEquals(1, response.renewalNumber());

        assertEquals(
            PolicyRenewalStatus.REQUESTED,
            response.status()
        );

        verify(premiumCalculationService).calculate(
            any(PremiumCalculationRequest.class)
        );

        verify(renewalRepository).save(
            any(PolicyRenewal.class)
        );
    }

    @Test
    void createRenewalQuote_shouldRejectDuplicateActiveRenewal() {

        when(renewalRepository.existsByOldPolicy_IdAndStatusIn(
            eq(1L), anyList()
        )).thenReturn(true);

        assertThrows(
            org.springframework.web.server.ResponseStatusException.class,
            () -> service.createRenewalQuote(1L)
        );

        verify(premiumCalculationService, never())
            .calculate(any());
    }
}
