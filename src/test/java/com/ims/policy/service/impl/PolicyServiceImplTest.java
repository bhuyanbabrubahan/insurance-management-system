package com.ims.policy.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.customer.entity.Customer;
import com.ims.customer.enums.CustomerStatus;
import com.ims.customer.enums.KycStatus;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.enums.InsurerStatus;
import com.ims.plan.entity.InsurancePlan;
import com.ims.plan.enums.PlanStatus;
import com.ims.plan.enums.PremiumFrequency;
import com.ims.policy.dto.PolicyCreateRequest;
import com.ims.policy.entity.Policy;
import com.ims.policy.entity.PremiumQuote;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.enums.QuoteStatus;
import com.ims.policy.repository.PolicyRepository;
import com.ims.policy.repository.PremiumQuoteRepository;
import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ProductStatus;

@ExtendWith(MockitoExtension.class)
class PolicyServiceImplTest {

    @Mock
    private PolicyRepository policyRepository;

    @Mock
    private PremiumQuoteRepository quoteRepository;

    @Mock
    private ResourceOwnershipGuard ownershipGuard;

    @InjectMocks
    private PolicyServiceImpl service;

    @Test
    void shouldCreatePolicyInPendingPaymentStatus() {

        Insurer insurer = new Insurer();
        insurer.setId(1L);
        insurer.setStatus(InsurerStatus.ACTIVE);

        InsuranceProduct product = new InsuranceProduct();
        product.setId(10L);
        product.setInsurer(insurer);
        product.setStatus(ProductStatus.ACTIVE);

        InsurancePlan plan = new InsurancePlan();
        plan.setId(100L);
        plan.setProduct(product);
        plan.setPlanName("Health Plus");
        plan.setStatus(PlanStatus.ACTIVE);

        Customer customer = new Customer();
        customer.setId(20L);
        customer.setInsurerId(1L);
        customer.setFullName("Asha Sharma");
        customer.setStatus(CustomerStatus.ACTIVE);
        customer.setKycStatus(KycStatus.VERIFIED);

        PremiumQuote quote = new PremiumQuote();
        quote.setId(50L);
        quote.setInsurerId(1L);
        quote.setCustomer(customer);
        quote.setPlan(plan);
        quote.setQuoteNumber("QUO-123456789ABC");
        quote.setSumInsured(new BigDecimal("1000000.00"));
        quote.setBasePremium(new BigDecimal("10000.00"));
        quote.setTaxRate(new BigDecimal("18.00"));
        quote.setTaxAmount(new BigDecimal("1800.00"));
        quote.setApplicableCharges(new BigDecimal("250.00"));
        quote.setTotalPremium(new BigDecimal("12050.00"));
        quote.setPremiumFrequency(PremiumFrequency.ANNUAL);
        quote.setStatus(QuoteStatus.QUOTED);
        quote.setValidUntil(Instant.now().plusSeconds(600));

        when(ownershipGuard.isSuperAdmin()).thenReturn(false);
        when(ownershipGuard.currentInsurerId()).thenReturn(1L);

        when(quoteRepository.findById(50L))
            .thenReturn(Optional.of(quote));

        when(policyRepository.existsByQuote_Id(50L))
            .thenReturn(false);

        when(quoteRepository.save(any(PremiumQuote.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        when(policyRepository.save(any(Policy.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = start.plusYears(1).minusDays(1);

        var response = service.create(
            new PolicyCreateRequest(50L, start, end)
        );

        assertEquals(
            PolicyStatus.PENDING_PAYMENT,
            response.status()
        );

        assertNotNull(response.policyNumber());

        assertEquals(
            new BigDecimal("12050.00"),
            response.totalPremium()
        );

        assertEquals(QuoteStatus.CONSUMED, quote.getStatus());

        verify(policyRepository).save(any(Policy.class));
    }
}