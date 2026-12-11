package com.ims.pricing.service.impl;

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

import com.ims.auth.security.CustomUserDetails;
import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.customer.entity.Customer;
import com.ims.customer.enums.CustomerStatus;
import com.ims.customer.repository.CustomerRepository;
import com.ims.insurer.entity.Insurer;
import com.ims.insurer.enums.InsurerStatus;
import com.ims.plan.entity.InsurancePlan;
import com.ims.plan.enums.PlanStatus;
import com.ims.plan.enums.PremiumFrequency;
import com.ims.plan.repository.PlanRepository;
import com.ims.policy.entity.PremiumQuote;
import com.ims.policy.enums.QuoteStatus;
import com.ims.policy.repository.PremiumQuoteRepository;
import com.ims.pricing.dto.PremiumCalculationRequest;
import com.ims.pricing.entity.PlanPricingConfiguration;
import com.ims.pricing.repository.PlanPricingConfigurationRepository;
import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ProductStatus;

@ExtendWith(MockitoExtension.class)
class PremiumCalculationServiceImplTest {

    @Mock
    private PlanRepository planRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private PlanPricingConfigurationRepository pricingRepository;

    @Mock
    private PremiumQuoteRepository quoteRepository;

    @Mock
    private ResourceOwnershipGuard ownershipGuard;

    @InjectMocks
    private PremiumCalculationServiceImpl service;

    @Test
    void shouldCalculatePremiumAndCreateQuote() {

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
        plan.setStatus(PlanStatus.ACTIVE);
        plan.setBasePremium(new BigDecimal("5000.00"));
        plan.setPremiumFrequency(PremiumFrequency.ANNUAL);
        plan.setMinSumInsured(new BigDecimal("100000.00"));
        plan.setMaxSumInsured(new BigDecimal("2000000.00"));

        Customer customer = new Customer();
        customer.setId(20L);
        customer.setInsurerId(1L);
        customer.setStatus(CustomerStatus.ACTIVE);

        PlanPricingConfiguration config =
            new PlanPricingConfiguration();

        config.setPlan(plan);
        config.setBaseSumInsured(new BigDecimal("500000.00"));
        config.setTaxRate(new BigDecimal("18.00"));
        config.setApplicableCharges(new BigDecimal("250.00"));

        when(ownershipGuard.isSuperAdmin()).thenReturn(false);
        when(ownershipGuard.currentInsurerId()).thenReturn(1L);

        when(planRepository.findById(100L))
            .thenReturn(Optional.of(plan));

        when(customerRepository.findById(20L))
            .thenReturn(Optional.of(customer));

        when(pricingRepository.findByPlan_Id(100L))
            .thenReturn(Optional.of(config));

        when(quoteRepository.save(any(PremiumQuote.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.calculate(
            new PremiumCalculationRequest(
                20L,
                100L,
                new BigDecimal("1000000.00")
            )
        );

        assertEquals(
            new BigDecimal("10000.00"),
            response.basePremium()
        );

        assertEquals(
            new BigDecimal("1800.00"),
            response.taxAmount()
        );

        assertEquals(
            new BigDecimal("12050.00"),
            response.totalPremium()
        );

        assertEquals(QuoteStatus.QUOTED, response.status());

        assertNotNull(response.quoteNumber());

        verify(quoteRepository).save(any(PremiumQuote.class));
    }
}