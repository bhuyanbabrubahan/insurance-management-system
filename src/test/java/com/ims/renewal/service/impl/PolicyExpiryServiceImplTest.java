package com.ims.renewal.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ims.policy.entity.Policy;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.repository.PolicyRepository;

@ExtendWith(MockitoExtension.class)
class PolicyExpiryServiceImplTest {

    @Mock
    private PolicyRepository policyRepository;

    private PolicyExpiryServiceImpl service;

    @BeforeEach
    void setUp() {

        Clock fixedClock = Clock.fixed(
                Instant.parse("2026-12-11T06:00:00Z"),
                ZoneId.of("Asia/Kolkata")
        );

        service = new PolicyExpiryServiceImpl(
                policyRepository,
                fixedClock
        );
    }

    @Test
    void expirePolicies_shouldExpirePastDatePolicies() {

        Policy policy1 = new Policy();
        policy1.setStatus(PolicyStatus.ACTIVE);

        Policy policy2 = new Policy();
        policy2.setStatus(PolicyStatus.ACTIVE);

        when(policyRepository
                .findAllByStatusAndPolicyEndDateBefore(
                    PolicyStatus.ACTIVE,
                    LocalDate.of(2026, 12, 11)
                ))
                .thenReturn(List.of(policy1, policy2));

        when(policyRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        int count = service.expirePolicies();

        assertEquals(2, count);
        assertEquals(PolicyStatus.EXPIRED, policy1.getStatus());
        assertEquals(PolicyStatus.EXPIRED, policy2.getStatus());

        verify(policyRepository).saveAll(anyList());
    }

    @Test
    void expirePolicies_shouldReturnZeroWhenNoPoliciesExpired() {

        when(policyRepository
                .findAllByStatusAndPolicyEndDateBefore(
                    eq(PolicyStatus.ACTIVE),
                    any(LocalDate.class)
                ))
                .thenReturn(List.of());

        int count = service.expirePolicies();

        assertEquals(0, count);

        verify(policyRepository, never()).saveAll(anyList());
    }
}