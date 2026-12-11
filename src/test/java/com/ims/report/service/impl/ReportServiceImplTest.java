package com.ims.report.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;

import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.customer.entity.Customer;
import com.ims.insurer.repository.InsurerRepository;
import com.ims.payment.repository.PaymentRepository;
import com.ims.plan.entity.InsurancePlan;
import com.ims.policy.entity.Policy;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.repository.PolicyRepository;
import com.ims.policy.repository.PremiumQuoteRepository;

@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    @Mock private PolicyRepository policyRepository;
    @Mock private PremiumQuoteRepository quoteRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private ResourceOwnershipGuard ownershipGuard;
    @Mock private JdbcTemplate jdbcTemplate;
    @Mock private InsurerRepository insurerRepository;

    private ReportServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ReportServiceImpl(
                policyRepository,
                quoteRepository,
                paymentRepository,
                ownershipGuard,
                jdbcTemplate,
                insurerRepository
        );

        lenient().when(ownershipGuard.isSuperAdmin()).thenReturn(false);
        lenient().when(ownershipGuard.currentInsurerId()).thenReturn(1L);
    }

    @Test
    void dashboard_shouldReturnInsurerSummary() {
        when(policyRepository.countByInsurerId(1L)).thenReturn(5L);
        when(policyRepository.countByInsurerIdAndStatus(
                1L, PolicyStatus.ACTIVE)).thenReturn(3L);
        when(policyRepository.countByInsurerIdAndStatus(
                1L, PolicyStatus.EXPIRED)).thenReturn(1L);
        when(policyRepository.countByInsurerIdAndStatus(
                1L, PolicyStatus.PENDING_PAYMENT)).thenReturn(1L);

        when(quoteRepository.countByInsurerId(1L)).thenReturn(4L);
        when(quoteRepository.countByInsurerIdAndStatus(anyLong(), any()))
                .thenReturn(2L);
        when(quoteRepository.sumQuotedPremiumByInsurerId(1L))
                .thenReturn(new BigDecimal("50000.00"));

        when(paymentRepository.countByInsurerId(1L)).thenReturn(4L);
        when(paymentRepository.countByInsurerIdAndStatus(anyLong(), any()))
                .thenReturn(2L);
        when(paymentRepository.sumSuccessfulPaymentsByInsurerId(1L))
                .thenReturn(new BigDecimal("30000.00"));

        when(jdbcTemplate.queryForMap(anyString(), eq(1L)))
                .thenReturn(Map.of(
                        "total_claims", 3L,
                        "settled_claims", 1L,
                        "total_claimed_amount", new BigDecimal("25000.00"),
                        "total_settled_amount", new BigDecimal("10000.00")
                ));

        var response = service.dashboard(1L);

        assertEquals(5L, response.totalPolicies());
        assertEquals(3L, response.activePolicies());
        assertEquals(4L, response.totalQuotes());
        assertEquals(new BigDecimal("50000.00"),
                response.totalQuotedPremium());
        assertEquals(4L, response.totalPayments());
        assertEquals(new BigDecimal("30000.00"),
                response.totalCollectedAmount());
        assertEquals(3L, response.totalClaims());
        assertEquals(1L, response.settledClaims());
    }

    @Test
    void policies_shouldReturnPagedPolicyRows() {
        Customer customer = new Customer();
        customer.setFullName("Test Customer");

        InsurancePlan plan = new InsurancePlan();
        plan.setPlanName("Health Plus");

        Policy policy = new Policy();
        policy.setId(10L);
        policy.setPolicyNumber("POL-TEST-001");
        policy.setCustomer(customer);
        policy.setPlan(plan);
        policy.setStatus(PolicyStatus.ACTIVE);
        policy.setSumInsured(new BigDecimal("100000"));
        policy.setTotalPremium(new BigDecimal("12000"));

        var pageable = PageRequest.of(0, 10);

        when(policyRepository.findReportPage(
                eq(1L),
                eq(PolicyStatus.ACTIVE),
                isNull(),
                isNull(),
                eq(pageable)
        )).thenReturn(new PageImpl<>(java.util.List.of(policy)));

        var response = service.policies(
                1L, PolicyStatus.ACTIVE, null, null, pageable
        );

        assertEquals(1, response.getTotalElements());
        assertEquals("POL-TEST-001", response.getContent().get(0).policyNumber());
        assertEquals("Test Customer",
                response.getContent().get(0).customerName());
        assertEquals("Health Plus",
                response.getContent().get(0).planName());
    }

    @Test
    void dashboard_shouldRejectAnotherInsurersData() {
        when(ownershipGuard.currentInsurerId()).thenReturn(99L);

        assertThrows(
                AccessDeniedException.class,
                () -> service.dashboard(1L)
        );

        verifyNoInteractions(policyRepository);
        verifyNoInteractions(quoteRepository);
        verifyNoInteractions(paymentRepository);
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    void policies_shouldRejectInvalidDateRange() {
        Instant from = Instant.parse("2026-12-20T00:00:00Z");
        Instant to = Instant.parse("2026-12-10T00:00:00Z");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.policies(
                        1L,
                        null,
                        from,
                        to,
                        PageRequest.of(0, 10)
                )
        );

        verify(policyRepository, never()).findReportPage(
                anyLong(), any(), any(), any(), any()
        );
    }

    @Test
    void policies_shouldRejectPageSizeAbove100() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.policies(
                        1L,
                        null,
                        null,
                        null,
                        PageRequest.of(0, 101)
                )
        );

        verify(policyRepository, never()).findReportPage(
                anyLong(), any(), any(), any(), any()
        );
    }
}