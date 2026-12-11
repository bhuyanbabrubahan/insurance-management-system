package com.ims.claim.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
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
import org.springframework.security.access.AccessDeniedException;

import com.ims.claim.dto.ClaimCreateRequest;
import com.ims.claim.dto.ClaimDecisionRequest;
import com.ims.claim.dto.ClaimSettlementRequest;
import com.ims.claim.entity.Claim;
import com.ims.claim.enums.ClaimStatus;
import com.ims.claim.repository.ClaimRepository;
import com.ims.common.security.ResourceOwnershipGuard;
import com.ims.customer.entity.Customer;
import com.ims.notification.service.NotificationService;
import com.ims.policy.entity.Policy;
import com.ims.policy.enums.PolicyStatus;
import com.ims.policy.repository.PolicyRepository;

@ExtendWith(MockitoExtension.class)
class ClaimServiceImplTest {

    @Mock
    private ClaimRepository claimRepository;

    @Mock
    private PolicyRepository policyRepository;

    @Mock
    private ResourceOwnershipGuard ownershipGuard;
    
    @Mock
    private NotificationService notificationService;

    private ClaimServiceImpl claimService;

    private Clock clock;

    private Policy policy;

    private Claim claim;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(
                Instant.parse("2026-12-11T10:00:00Z"),
                ZoneId.of("Asia/Kolkata")
        );

        claimService = new ClaimServiceImpl(
                claimRepository,
                policyRepository,
                ownershipGuard,
                clock,
                notificationService
        );

        policy = new Policy();
        policy.setId(1L);
        policy.setPolicyNumber("POL-TEST-001");
        policy.setInsurerId(1L);
        policy.setStatus(PolicyStatus.ACTIVE);
        policy.setPolicyStartDate(LocalDate.of(2026, 12, 1));
        policy.setPolicyEndDate(LocalDate.of(2027, 12, 1));
        policy.setSumInsured(new BigDecimal("100000"));

        Customer customer = new Customer();
        customer.setId(10L);
        policy.setCustomer(customer);

        claim = new Claim();
        claim.setId(1L);
        claim.setClaimNumber("CLM-TEST-001");
        claim.setPolicy(policy);
        claim.setInsurerId(1L);
        claim.setClaimType("ACCIDENT");
        claim.setDescription("Vehicle accident");
        claim.setIncidentDate(LocalDate.of(2026, 12, 10));
        claim.setClaimedAmount(new BigDecimal("25000"));
        claim.setStatus(ClaimStatus.SUBMITTED);

        lenient().when(ownershipGuard.isSuperAdmin()).thenReturn(false);
        lenient().when(ownershipGuard.currentInsurerId()).thenReturn(1L);
        lenient().when(ownershipGuard.currentUserId()).thenReturn(2L);
    }

    @Test
    void create_shouldCreateClaim_whenPolicyIsActiveAndIncidentIsCovered() {
        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        when(claimRepository.save(any(Claim.class)))
                .thenAnswer(invocation -> {
                    Claim saved = invocation.getArgument(0);
                    saved.setId(1L);
                    saved.setClaimNumber("CLM-TEST-001");
                    return saved;
                });

        ClaimCreateRequest request = new ClaimCreateRequest(
                1L,
                "ACCIDENT",
                LocalDate.of(2026, 12, 10),
                "Vehicle accident",
                new BigDecimal("25000")
        );

        var response = claimService.create(request);

        assertNotNull(response);
        assertEquals(1L, response.policyId());
        assertEquals("ACCIDENT", response.claimType());
        assertEquals(ClaimStatus.SUBMITTED, response.status());
        assertEquals(new BigDecimal("25000"), response.claimedAmount());

        verify(claimRepository).save(any(Claim.class));

        verify(notificationService).notifyClaimSubmitted(
                any(Claim.class)
        );
    }

    @Test
    void create_shouldRejectIncidentDateBeforePolicyCoverage() {
        policy.setPolicyStartDate(LocalDate.of(2026, 12, 12));

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        ClaimCreateRequest request = new ClaimCreateRequest(
                1L,
                "ACCIDENT",
                LocalDate.of(2026, 12, 11),
                "Incident before coverage",
                new BigDecimal("25000")
        );

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> claimService.create(request)
        );

        verify(claimRepository, never()).save(any(Claim.class));

        verify(notificationService, never())
                .notifyClaimSubmitted(any(Claim.class));
    }

    @Test
    void create_shouldRejectFutureIncidentDate() {
        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        ClaimCreateRequest request = new ClaimCreateRequest(
                1L,
                "ACCIDENT",
                LocalDate.of(2026, 12, 12),
                "Future incident",
                new BigDecimal("25000")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> claimService.create(request)
        );

        verify(claimRepository, never()).save(any(Claim.class));

        verify(notificationService, never())
                .notifyClaimSubmitted(any(Claim.class));
    }

    @Test
    void create_shouldRejectClaimAmountWhenZeroOrNegative() {
        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        ClaimCreateRequest request = new ClaimCreateRequest(
                1L,
                "ACCIDENT",
                LocalDate.of(2026, 12, 10),
                "Invalid amount",
                BigDecimal.ZERO
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> claimService.create(request)
        );

        verify(claimRepository, never()).save(any(Claim.class));

        verify(notificationService, never())
                .notifyClaimSubmitted(any(Claim.class));
    }

    @Test
    void startReview_shouldMoveSubmittedClaimToUnderReview() {
        when(claimRepository.findById(1L))
                .thenReturn(Optional.of(claim));
        when(claimRepository.save(any(Claim.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = claimService.startReview(1L);

        assertEquals(ClaimStatus.UNDER_REVIEW, response.status());
        assertEquals(2L, response.reviewedBy());
        assertNotNull(response.reviewStartedAt());
        verify(claimRepository).save(claim);
    }

    @Test
    void startReview_shouldRejectClaimThatIsNotSubmitted() {
        claim.setStatus(ClaimStatus.UNDER_REVIEW);

        when(claimRepository.findById(1L))
                .thenReturn(Optional.of(claim));

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> claimService.startReview(1L)
        );

        verify(claimRepository, never()).save(any(Claim.class));
    }

    @Test
    void decide_shouldApproveClaimWithinClaimedAndInsuredAmounts() {
        claim.setStatus(ClaimStatus.UNDER_REVIEW);

        when(claimRepository.findById(1L))
                .thenReturn(Optional.of(claim));
        when(claimRepository.save(any(Claim.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ClaimDecisionRequest request = new ClaimDecisionRequest(
                ClaimStatus.APPROVED,
                new BigDecimal("20000"),
                "Documents verified"
        );

        var response = claimService.decide(1L, request);

        assertEquals(ClaimStatus.APPROVED, response.status());
        assertEquals(new BigDecimal("20000"), response.approvedAmount());
        assertEquals("Documents verified", response.reviewRemarks());
        assertNotNull(response.decisionAt());
        verify(notificationService).notifyClaimDecision(
                any(Claim.class)
        );
    }

    @Test
    void decide_shouldRejectApprovalAmountGreaterThanClaimedAmount() {
        claim.setStatus(ClaimStatus.UNDER_REVIEW);

        when(claimRepository.findById(1L))
                .thenReturn(Optional.of(claim));

        ClaimDecisionRequest request = new ClaimDecisionRequest(
                ClaimStatus.APPROVED,
                new BigDecimal("30000"),
                "Invalid approval amount"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> claimService.decide(1L, request)
        );

        verify(claimRepository, never()).save(any(Claim.class));

        verify(notificationService, never())
                .notifyClaimDecision(any(Claim.class));
    }

    @Test
    void decide_shouldRejectClaimWithoutRemarks() {
        claim.setStatus(ClaimStatus.UNDER_REVIEW);

        when(claimRepository.findById(1L))
                .thenReturn(Optional.of(claim));

        ClaimDecisionRequest request = new ClaimDecisionRequest(
                ClaimStatus.REJECTED,
                null,
                " "
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> claimService.decide(1L, request)
        );

        verify(claimRepository, never()).save(any(Claim.class));

        verify(notificationService, never())
                .notifyClaimDecision(any(Claim.class));
    }

    @Test
    void settle_shouldSetApprovedClaimToSettled() {
        claim.setStatus(ClaimStatus.APPROVED);
        claim.setApprovedAmount(new BigDecimal("20000"));

        when(claimRepository.findById(1L))
                .thenReturn(Optional.of(claim));
        when(claimRepository.save(any(Claim.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ClaimSettlementRequest request =
                new ClaimSettlementRequest("CLM-SETTLEMENT-TEST-001");

        var response = claimService.settle(1L, request);

        assertEquals(ClaimStatus.SETTLED, response.status());
        assertEquals(
                "CLM-SETTLEMENT-TEST-001",
                response.settlementReference()
        );
        assertEquals(2L, response.settledBy());
        assertNotNull(response.settledAt());
        
        verify(notificationService).notifyClaimSettled(
                any(Claim.class)
        );
    }

    @Test
    void settle_shouldRejectClaimThatIsNotApproved() {
        claim.setStatus(ClaimStatus.SUBMITTED);

        when(claimRepository.findById(1L))
                .thenReturn(Optional.of(claim));

        ClaimSettlementRequest request =
                new ClaimSettlementRequest("CLM-SETTLEMENT-TEST-001");

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> claimService.settle(1L, request)
        );

        verify(claimRepository, never()).save(any(Claim.class));

        verify(notificationService, never())
                .notifyClaimSettled(any(Claim.class));
    }

    @Test
    void getById_shouldDenyAccessToAnotherInsurersClaim() {
        when(claimRepository.findById(1L))
                .thenReturn(Optional.of(claim));
        when(ownershipGuard.currentInsurerId()).thenReturn(99L);

        assertThrows(
                AccessDeniedException.class,
                () -> claimService.getById(1L)
        );
    }

    @Test
    void getById_shouldAllowSuperAdminToAccessAnyClaim() {
        when(claimRepository.findById(1L))
                .thenReturn(Optional.of(claim));
        when(ownershipGuard.isSuperAdmin()).thenReturn(true);

        var response = claimService.getById(1L);

        assertEquals(1L, response.id());
        assertEquals("CLM-TEST-001", response.claimNumber());
    }
}