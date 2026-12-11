package com.ims.renewal.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.policy.dto.PolicyCreateRequest;
import com.ims.policy.dto.PolicyResponse;
import com.ims.policy.entity.Policy;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.repository.PolicyRepository;
import com.ims.policy.service.PolicyService;
import com.ims.pricing.dto.PremiumCalculationRequest;
import com.ims.pricing.dto.PremiumQuoteResponse;
import com.ims.pricing.service.PremiumCalculationService;
import com.ims.renewal.dto.PolicyRenewalResponse;
import com.ims.renewal.dto.RenewalEligibilityResponse;
import com.ims.renewal.entity.PolicyRenewal;
import com.ims.renewal.enums.PolicyRenewalStatus;
import com.ims.renewal.repository.PolicyRenewalRepository;
import com.ims.renewal.service.PolicyRenewalService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PolicyRenewalServiceImpl implements PolicyRenewalService {

    private static final int RENEWAL_WINDOW_DAYS = 60;

    private static final List<PolicyRenewalStatus> ACTIVE_RENEWAL_STATUSES =
            List.of(
                PolicyRenewalStatus.REQUESTED,
                PolicyRenewalStatus.POLICY_CREATED
            );

    private final PolicyRepository policyRepository;
    private final PolicyRenewalRepository renewalRepository;
    private final PremiumCalculationService premiumCalculationService;
    private final PolicyService policyService;
    private final ResourceOwnershipGuard ownershipGuard;
    private final Clock renewalClock;

    @Override
    public RenewalEligibilityResponse checkEligibility(Long policyId) {

        Policy policy = getAccessiblePolicy(policyId);

        LocalDate today = today();
        LocalDate endDate = policy.getPolicyEndDate();
        LocalDate eligibleFrom = endDate.minusDays(RENEWAL_WINDOW_DAYS);

        boolean eligible =
                policy.getStatus() == PolicyStatus.ACTIVE
                && !today.isBefore(eligibleFrom)
                && !today.isAfter(endDate);

        String reason;

        if (policy.getStatus() != PolicyStatus.ACTIVE) {
            reason = "Only active policies can be renewed";
        } else if (today.isBefore(eligibleFrom)) {
            reason = "Renewal window has not started yet";
        } else if (today.isAfter(endDate)) {
            reason = "Policy has already expired";
        } else {
            reason = "Policy is eligible for renewal";
        }

        return new RenewalEligibilityResponse(
                policy.getId(),
                policy.getPolicyNumber(),
                eligible,
                reason,
                endDate,
                eligibleFrom,
                endDate
        );
    }

    @Override
    @Transactional
    public PolicyRenewalResponse createRenewalQuote(Long policyId) {

        Policy policy = getAccessiblePolicy(policyId);

        RenewalEligibilityResponse eligibility =
                checkEligibility(policyId);

        if (!eligibility.eligible()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    eligibility.reason()
            );
        }

        if (renewalRepository.existsByOldPolicy_IdAndStatusIn(
                policyId, ACTIVE_RENEWAL_STATUSES)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An active renewal request already exists"
            );
        }

        PremiumCalculationRequest request =
                new PremiumCalculationRequest(
                        policy.getCustomer().getId(),
                        policy.getPlan().getId(),
                        policy.getSumInsured()
                );

        PremiumQuoteResponse quote =
                premiumCalculationService.calculate(request);

        if (quote == null || quote.id() == null) {
            throw new IllegalStateException(
                    "Premium calculation did not return a valid quote"
            );
        }

        if (!policy.getInsurerId().equals(quote.insurerId())
                || !policy.getCustomer().getId().equals(quote.customerId())
                || !policy.getPlan().getId().equals(quote.planId())) {

            throw new IllegalStateException(
                    "Generated quote does not match the existing policy"
            );
        }

        int renewalNumber = Math.toIntExact(
                renewalRepository.countByOldPolicy_Id(policyId) + 1
        );

        PolicyRenewal renewal = new PolicyRenewal();
        renewal.setOldPolicy(policy);
        renewal.setQuoteId(quote.id());
        renewal.setRenewalNumber(renewalNumber);
        renewal.setStatus(PolicyRenewalStatus.REQUESTED);
        renewal.setEligibleFrom(eligibility.eligibleFrom());
        renewal.setRequestedAt(Instant.now(renewalClock));

        return toResponse(renewalRepository.save(renewal));
    }

    @Override
    @Transactional
    public PolicyRenewalResponse confirmRenewal(Long renewalId) {

        PolicyRenewal renewal = getAccessibleRenewal(renewalId);

        if (renewal.getStatus() != PolicyRenewalStatus.REQUESTED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only requested renewals can be confirmed"
            );
        }

        Policy oldPolicy = renewal.getOldPolicy();

        RenewalEligibilityResponse eligibility =
                checkEligibility(oldPolicy.getId());

        if (!eligibility.eligible()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    eligibility.reason()
            );
        }

        LocalDate newStartDate =
                oldPolicy.getPolicyEndDate().plusDays(1);

        long durationDays =
                java.time.temporal.ChronoUnit.DAYS.between(
                        oldPolicy.getPolicyStartDate(),
                        oldPolicy.getPolicyEndDate()
                );

        LocalDate newEndDate = newStartDate.plusDays(durationDays);

        PolicyCreateRequest request = new PolicyCreateRequest(
                renewal.getQuoteId(),
                newStartDate,
                newEndDate
        );

        PolicyResponse createdPolicy = policyService.create(request);

        Policy renewedPolicy = policyRepository.findById(createdPolicy.id())
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Newly created policy not found: " + createdPolicy.id()
                    )
                );

        renewal.setRenewedPolicy(renewedPolicy);
        renewal.setStatus(PolicyRenewalStatus.POLICY_CREATED);

        return toResponse(renewalRepository.save(renewal));
    }

    @Override
    public List<PolicyRenewalResponse> getRenewalHistory(Long policyId) {

        getAccessiblePolicy(policyId);

        return renewalRepository
                .findAllByOldPolicy_IdOrderByRenewalNumberDesc(policyId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public PolicyRenewalResponse getRenewal(Long renewalId) {
        return toResponse(getAccessibleRenewal(renewalId));
    }

    @Override
    @Transactional
    public void completeRenewalAfterPayment(Long renewedPolicyId) {

        PolicyRenewal renewal =
                renewalRepository.findByRenewedPolicy_Id(renewedPolicyId)
                    .orElse(null);

        // Normal policy payment: no renewal record exists.
        if (renewal == null) {
            return;
        }

        Policy renewedPolicy = renewal.getRenewedPolicy();

        if (renewedPolicy == null
                || renewedPolicy.getStatus() != PolicyStatus.ACTIVE) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Renewed policy is not active after payment"
            );
        }

        if (renewal.getStatus() == PolicyRenewalStatus.COMPLETED) {
            return;
        }

        if (renewal.getStatus()
                != PolicyRenewalStatus.POLICY_CREATED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Renewal is not ready for completion"
            );
        }

        renewal.setStatus(PolicyRenewalStatus.COMPLETED);
        renewal.setCompletedAt(Instant.now(renewalClock));

        renewalRepository.save(renewal);
    }

    private Policy getAccessiblePolicy(Long policyId) {

        if (ownershipGuard.isSuperAdmin()) {
            return policyRepository.findById(policyId)
                    .orElseThrow(() ->
                        new ResourceNotFoundException(
                            "Policy not found: " + policyId
                        )
                    );
        }

        return policyRepository.findByIdAndInsurerId(
                    policyId,
                    ownershipGuard.currentInsurerId()
                )
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Policy not found: " + policyId
                    )
                );
    }

    private PolicyRenewal getAccessibleRenewal(Long renewalId) {

        PolicyRenewal renewal = renewalRepository.findById(renewalId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Renewal not found: " + renewalId
                    )
                );

        getAccessiblePolicy(renewal.getOldPolicy().getId());

        return renewal;
    }

    private LocalDate today() {
        return LocalDate.now(renewalClock);
    }

    private PolicyRenewalResponse toResponse(PolicyRenewal renewal) {

        Policy oldPolicy = renewal.getOldPolicy();
        Policy renewedPolicy = renewal.getRenewedPolicy();

        return new PolicyRenewalResponse(
                renewal.getId(),
                oldPolicy.getId(),
                oldPolicy.getPolicyNumber(),
                renewal.getQuoteId(),
                renewedPolicy != null ? renewedPolicy.getId() : null,
                renewedPolicy != null
                        ? renewedPolicy.getPolicyNumber()
                        : null,
                renewal.getRenewalNumber(),
                renewal.getStatus(),
                renewal.getEligibleFrom(),
                renewal.getRequestedAt(),
                renewal.getCompletedAt()
        );
    }
}