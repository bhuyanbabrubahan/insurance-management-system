package com.ims.renewal.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.policy.entity.Policy;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.repository.PolicyRepository;
import com.ims.renewal.service.PolicyExpiryService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PolicyExpiryServiceImpl implements PolicyExpiryService {

    private final PolicyRepository policyRepository;
    private final Clock renewalClock;

    @Override
    @Transactional
    public int expirePolicies() {

        LocalDate today = LocalDate.now(renewalClock);

        List<Policy> expiredPolicies =
                policyRepository.findAllByStatusAndPolicyEndDateBefore(
                        PolicyStatus.ACTIVE,
                        today
                );

        if (expiredPolicies.isEmpty()) {
            return 0;
        }

        expiredPolicies.forEach(policy ->
                policy.setStatus(PolicyStatus.EXPIRED)
        );

        policyRepository.saveAll(expiredPolicies);

        return expiredPolicies.size();
    }
}