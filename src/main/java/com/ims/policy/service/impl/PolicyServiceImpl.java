package com.ims.policy.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.security.ResourceOwnershipGuard;

import com.ims.customer.entity.Customer;
import com.ims.customer.enums.CustomerStatus;
import com.ims.customer.enums.KycStatus;

import com.ims.insurer.enums.InsurerStatus;

import com.ims.plan.entity.InsurancePlan;
import com.ims.plan.enums.PlanStatus;

import com.ims.policy.dto.PolicyCreateRequest;
import com.ims.policy.dto.PolicyResponse;
import com.ims.policy.entity.Policy;
import com.ims.policy.entity.PremiumQuote;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.enums.QuoteStatus;
import com.ims.policy.repository.PolicyRepository;
import com.ims.policy.repository.PremiumQuoteRepository;
import com.ims.policy.service.PolicyService;

import com.ims.product.enums.ProductStatus;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PolicyServiceImpl implements PolicyService {

    private final PolicyRepository policyRepository;

    private final PremiumQuoteRepository quoteRepository;

    private final ResourceOwnershipGuard ownershipGuard;

    // ------------------------------------------------
    // CREATE POLICY FROM PREMIUM QUOTE
    // ------------------------------------------------

    @Override
    @Transactional
    public PolicyResponse create(PolicyCreateRequest request) {

        PremiumQuote quote = quoteRepository
            .findById(request.quoteId())
            .orElseThrow(() ->
                new ResourceNotFoundException(
                    "Premium quote not found with ID: "
                        + request.quoteId()
                )
            );

        validateInsurerAccess(quote.getInsurerId());

        if (quote.getStatus() != QuoteStatus.QUOTED) {
            throw new IllegalArgumentException(
                "This premium quote has already been used or is not valid"
            );
        }

        if (!quote.getValidUntil().isAfter(Instant.now())) {
            throw new IllegalArgumentException(
                "Premium quote has expired. Generate a new quote."
            );
        }

        if (policyRepository.existsByQuote_Id(quote.getId())) {
            throw new IllegalArgumentException(
                "A policy has already been created from this quote"
            );
        }

        Customer customer = quote.getCustomer();
        InsurancePlan plan = quote.getPlan();
        
     // Validate customer and plan ownership against quote insurer.
        if (!quote.getInsurerId().equals(customer.getInsurerId())
                || !quote.getInsurerId().equals(
                    plan.getProduct().getInsurer().getId()
                )) {

            throw new AccessDeniedException(
                "Customer, quote and plan must belong to the same insurer"
            );
        }

        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new IllegalArgumentException(
                "Inactive customer cannot purchase a policy"
            );
        }

        if (customer.getKycStatus() != KycStatus.VERIFIED) {
            throw new IllegalArgumentException(
                "Customer KYC must be VERIFIED before policy creation"
            );
        }

        if (plan.getStatus() != PlanStatus.ACTIVE) {
            throw new IllegalArgumentException(
                "Policy can only be created from an ACTIVE plan"
            );
        }

        if (plan.getProduct().getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalArgumentException(
                "Insurance product is not ACTIVE"
            );
        }

        if (plan.getProduct().getInsurer().getStatus()
                != InsurerStatus.ACTIVE) {

            throw new IllegalArgumentException(
                "Insurer is not ACTIVE"
            );
        }

        validatePolicyDates(
            request.policyStartDate(),
            request.policyEndDate()
        );

        Policy policy = new Policy();

        policy.setPolicyNumber(generatePolicyNumber());
        policy.setQuote(quote);
        policy.setInsurerId(quote.getInsurerId());
        policy.setCustomer(customer);
        policy.setPlan(plan);

        // Snapshot the quote values.
        // Future plan price changes must not alter this policy.
        policy.setSumInsured(quote.getSumInsured());
        policy.setBasePremium(quote.getBasePremium());
        policy.setTaxAmount(quote.getTaxAmount());
        policy.setTaxRate(quote.getTaxRate());
        policy.setApplicableCharges(
            quote.getApplicableCharges()
        );
        policy.setTotalPremium(quote.getTotalPremium());
        policy.setPremiumFrequency(
            quote.getPremiumFrequency()
        );

        policy.setPolicyStartDate(request.policyStartDate());
        policy.setPolicyEndDate(request.policyEndDate());

        // Policy becomes ACTIVE only after successful payment.
        policy.setStatus(PolicyStatus.PENDING_PAYMENT);

        quote.setStatus(QuoteStatus.CONSUMED);

        quoteRepository.save(quote);

        Policy saved = policyRepository.save(policy);

        return toResponse(saved);
    }

    // ------------------------------------------------
    // GET POLICY
    // ------------------------------------------------

    @Override
    public PolicyResponse getById(Long id) {

        Policy policy;

        if (ownershipGuard.isSuperAdmin()) {

            policy = policyRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Policy not found with ID: " + id
                    )
                );

        } else {

            Long insurerId = ownershipGuard.currentInsurerId();

            policy = policyRepository
                .findByIdAndInsurerId(id, insurerId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Policy not found with ID: " + id
                    )
                );
        }

        return toResponse(policy);
    }

    // ------------------------------------------------
    // VALIDATION
    // ------------------------------------------------

    private void validateInsurerAccess(Long insurerId) {

        if (!ownershipGuard.isSuperAdmin()
                && !insurerId.equals(
                    ownershipGuard.currentInsurerId()
                )) {

            throw new AccessDeniedException(
                "You are not authorized to issue policies for this insurer"
            );
        }
    }

    private void validatePolicyDates(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                "Policy start date and end date are required"
            );
        }

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                "Policy end date cannot be before start date"
            );
        }

        if (startDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                "Policy start date cannot be in the past"
            );
        }
    }

    private String generatePolicyNumber() {

        return "POL-"
            + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase(Locale.ROOT);
    }

    private PolicyResponse toResponse(Policy policy) {

        return new PolicyResponse(
            policy.getId(),
            policy.getPolicyNumber(),
            policy.getQuote().getId(),

            policy.getInsurerId(),
            policy.getCustomer().getId(),
            policy.getCustomer().getFullName(),
            policy.getPlan().getId(),
            policy.getPlan().getPlanName(),

            policy.getSumInsured(),
            policy.getBasePremium(),
            policy.getTaxRate(),
            policy.getTaxAmount(),
            policy.getApplicableCharges(),
            policy.getTotalPremium(),

            policy.getPremiumFrequency(),

            policy.getPolicyStartDate(),
            policy.getPolicyEndDate(),

            policy.getStatus(),
            policy.getIssuedAt()
        );
    }
}