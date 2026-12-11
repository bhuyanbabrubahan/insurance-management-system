package com.ims.pricing.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.security.ResourceOwnershipGuard;

import com.ims.customer.entity.Customer;
import com.ims.customer.enums.CustomerStatus;
import com.ims.customer.repository.CustomerRepository;

import com.ims.insurer.enums.InsurerStatus;

import com.ims.plan.entity.InsurancePlan;
import com.ims.plan.enums.PlanStatus;
import com.ims.plan.repository.PlanRepository;

import com.ims.policy.entity.PremiumQuote;
import com.ims.policy.enums.QuoteStatus;
import com.ims.policy.repository.PremiumQuoteRepository;

import com.ims.pricing.dto.PlanPricingConfigRequest;
import com.ims.pricing.dto.PremiumCalculationRequest;
import com.ims.pricing.dto.PremiumQuoteResponse;
import com.ims.pricing.entity.PlanPricingConfiguration;
import com.ims.pricing.repository.PlanPricingConfigurationRepository;
import com.ims.pricing.service.PremiumCalculationService;

import com.ims.product.enums.ProductStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PremiumCalculationServiceImpl
        implements PremiumCalculationService {

    private static final BigDecimal ONE_HUNDRED =
        new BigDecimal("100");

    private final PlanRepository planRepository;

    private final CustomerRepository customerRepository;

    private final PlanPricingConfigurationRepository pricingRepository;

    private final PremiumQuoteRepository quoteRepository;

    private final ResourceOwnershipGuard ownershipGuard;

    // ------------------------------------------------
    // CONFIGURE TAX, BASE SUM INSURED AND CHARGES
    // ------------------------------------------------

    @Override
    @Transactional
    public void configurePlanPricing(
            Long planId,
            PlanPricingConfigRequest request) {

        InsurancePlan plan = getPlan(planId);

        ownershipGuard.assertPlanAccess(plan);

        PlanPricingConfiguration existing =
            pricingRepository.findByPlan_Id(planId)
                .orElse(null);

        /*
         * Allow first-time pricing configuration for an
         * already ACTIVE plan, but do not silently change
         * live pricing after it has been configured.
         */
        if (plan.getStatus() == PlanStatus.ACTIVE
                && existing != null) {

            throw new IllegalArgumentException(
                "Pricing configuration of an active plan cannot be changed"
            );
        }

        validateBaseSumInsured(plan, request.baseSumInsured());

        PlanPricingConfiguration configuration =
            existing == null
                ? new PlanPricingConfiguration()
                : existing;

        configuration.setPlan(plan);
        configuration.setBaseSumInsured(request.baseSumInsured());
        configuration.setTaxRate(request.taxRate());
        configuration.setApplicableCharges(
            request.applicableCharges()
        );

        pricingRepository.save(configuration);
    }

    // ------------------------------------------------
    // PREMIUM CALCULATION AND QUOTE CREATION
    // ------------------------------------------------

    @Override
    @Transactional
    public PremiumQuoteResponse calculate(
            PremiumCalculationRequest request) {

        InsurancePlan plan = getPlan(request.planId());

        ownershipGuard.assertPlanAccess(plan);

        validatePlanIsPurchasable(plan);

        Customer customer = customerRepository
            .findById(request.customerId())
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Customer not found with ID: "
                        + request.customerId()
                )
            );

        Long insurerId = plan.getProduct()
            .getInsurer()
            .getId();

        validateCustomerOwnership(customer, insurerId);

        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new IllegalArgumentException(
                "Inactive customer cannot purchase an insurance plan"
            );
        }

        PlanPricingConfiguration pricing =
            pricingRepository.findByPlan_Id(plan.getId())
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "Pricing configuration is missing for this plan"
                    )
                );

        BigDecimal sumInsured = request.sumInsured()
            .setScale(2, RoundingMode.HALF_UP);

        validateSumInsured(plan, sumInsured);

        /*
         * Existing plan.basePremium represents the
         * premium for pricing.baseSumInsured.
         *
         * Example:
         * Base premium = 5,000
         * Base sum insured = 500,000
         * Requested sum insured = 1,000,000
         * Calculated base premium = 10,000
         */
        BigDecimal basePremium = plan.getBasePremium()
            .multiply(sumInsured)
            .divide(
                pricing.getBaseSumInsured(),
                2,
                RoundingMode.HALF_UP
            );

        BigDecimal taxAmount = basePremium
            .multiply(pricing.getTaxRate())
            .divide(
                ONE_HUNDRED,
                2,
                RoundingMode.HALF_UP
            );

        BigDecimal totalPremium = basePremium
            .add(taxAmount)
            .add(pricing.getApplicableCharges())
            .setScale(2, RoundingMode.HALF_UP);

        PremiumQuote quote = new PremiumQuote();

        quote.setQuoteNumber(generateReference("QUO"));
        quote.setInsurerId(insurerId);
        quote.setCustomer(customer);
        quote.setPlan(plan);
        quote.setSumInsured(sumInsured);
        quote.setBasePremium(basePremium);
        quote.setTaxRate(pricing.getTaxRate());
        quote.setTaxAmount(taxAmount);
        quote.setApplicableCharges(
            pricing.getApplicableCharges()
        );
        quote.setTotalPremium(totalPremium);
        quote.setPremiumFrequency(plan.getPremiumFrequency());
        quote.setStatus(QuoteStatus.QUOTED);
        quote.setValidUntil(
            Instant.now().plus(30, ChronoUnit.MINUTES)
        );

        PremiumQuote saved = quoteRepository.save(quote);

        return toResponse(saved);
    }

    // ------------------------------------------------
    // VALIDATION HELPERS
    // ------------------------------------------------

    private InsurancePlan getPlan(Long planId) {

        return planRepository.findById(planId)
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Insurance plan not found with ID: " + planId
                )
            );
    }

    private void validatePlanIsPurchasable(InsurancePlan plan) {

        if (plan.getStatus() != PlanStatus.ACTIVE) {
            throw new IllegalArgumentException(
                "Only ACTIVE plans can be purchased"
            );
        }

        if (plan.getProduct().getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalArgumentException(
                "The insurance product is not ACTIVE"
            );
        }

        if (plan.getProduct().getInsurer().getStatus()
                != InsurerStatus.ACTIVE) {

            throw new IllegalArgumentException(
                "The insurer is not ACTIVE"
            );
        }
    }

    private void validateCustomerOwnership(
            Customer customer,
            Long insurerId) {

        if (!insurerId.equals(customer.getInsurerId())) {
            throw new AccessDeniedException(
                "Customer and insurance plan belong to different insurers"
            );
        }

        if (!ownershipGuard.isSuperAdmin()
                && !insurerId.equals(
                    ownershipGuard.currentInsurerId()
                )) {

            throw new AccessDeniedException(
                "You are not authorized to calculate premium for this insurer"
            );
        }
    }

    private void validateBaseSumInsured(
            InsurancePlan plan,
            BigDecimal baseSumInsured) {

        if (baseSumInsured.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                "Base sum insured must be greater than zero"
            );
        }

        if (plan.getMinSumInsured().compareTo(BigDecimal.ZERO) > 0
                && baseSumInsured.compareTo(
                    plan.getMinSumInsured()
                ) < 0) {

            throw new IllegalArgumentException(
                "Base sum insured cannot be below plan minimum"
            );
        }

        if (plan.getMaxSumInsured().compareTo(BigDecimal.ZERO) > 0
                && baseSumInsured.compareTo(
                    plan.getMaxSumInsured()
                ) > 0) {

            throw new IllegalArgumentException(
                "Base sum insured cannot exceed plan maximum"
            );
        }
    }

    private void validateSumInsured(
            InsurancePlan plan,
            BigDecimal sumInsured) {

        if (sumInsured.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                "Sum insured must be greater than zero"
            );
        }

        if (plan.getMinSumInsured().compareTo(BigDecimal.ZERO) > 0
                && sumInsured.compareTo(
                    plan.getMinSumInsured()
                ) < 0) {

            throw new IllegalArgumentException(
                "Sum insured is below the plan minimum"
            );
        }

        if (plan.getMaxSumInsured().compareTo(BigDecimal.ZERO) > 0
                && sumInsured.compareTo(
                    plan.getMaxSumInsured()
                ) > 0) {

            throw new IllegalArgumentException(
                "Sum insured exceeds the plan maximum"
            );
        }
    }

    private String generateReference(String prefix) {

        return prefix + "-"
            + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase(Locale.ROOT);
    }

    private PremiumQuoteResponse toResponse(PremiumQuote quote) {

        return new PremiumQuoteResponse(
            quote.getId(),
            quote.getQuoteNumber(),
            quote.getInsurerId(),
            quote.getCustomer().getId(),
            quote.getPlan().getId(),
            quote.getSumInsured(),
            quote.getBasePremium(),
            quote.getTaxRate(),
            quote.getTaxAmount(),
            quote.getApplicableCharges(),
            quote.getTotalPremium(),
            quote.getPremiumFrequency(),
            quote.getStatus(),
            quote.getValidUntil()
        );
    }
}