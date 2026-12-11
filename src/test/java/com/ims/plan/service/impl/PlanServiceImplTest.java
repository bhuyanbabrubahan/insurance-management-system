package com.ims.plan.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ims.common.exception.DuplicateResourceException;
import com.ims.common.exception.ResourceNotFoundException;
import com.ims.common.security.ResourceOwnershipGuard;

import com.ims.insurer.entity.Insurer;

import com.ims.plan.dto.PlanRequest;
import com.ims.plan.dto.PlanResponse;
import com.ims.plan.dto.PlanUpdateRequest;
import com.ims.plan.entity.InsurancePlan;
import com.ims.plan.enums.PlanStatus;
import com.ims.plan.enums.PremiumFrequency;
import com.ims.plan.mapper.PlanMapper;
import com.ims.plan.repository.PlanRepository;
import com.ims.plan.service.PlanAuditService;

import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ProductStatus;
import com.ims.product.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class PlanServiceImplTest {

    @Mock
    private PlanRepository planRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private PlanMapper planMapper;

    @Mock
    private PlanAuditService auditService;

    @Mock
    private ResourceOwnershipGuard ownershipGuard;

    @InjectMocks
    private PlanServiceImpl planService;

    private InsuranceProduct product;
    private PlanResponse response;

    @BeforeEach
    void setUp() {

        Insurer insurer = new Insurer();
        insurer.setId(20L);

        product = new InsuranceProduct();
        product.setId(100L);
        product.setInsurer(insurer);
        product.setStatus(ProductStatus.ACTIVE);

        response = new PlanResponse(
                500L,
                100L,
                "MOTOR-BASIC",
                "Motor Basic Plan",
                "Basic motor plan",
                PlanStatus.DRAFT,
                BigDecimal.ZERO,
                PremiumFrequency.ANNUAL,
                18,
                65,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    @Test
    void create_shouldCreatePlanSuccessfully() {

        PlanRequest request = new PlanRequest(
                "motor-basic",
                "Motor Basic Plan",
                "Basic motor plan"
        );

        when(productRepository.findById(100L))
                .thenReturn(Optional.of(product));

        when(planRepository.existsByProduct_IdAndPlanCode(
                100L, "MOTOR-BASIC"))
                .thenReturn(false);

        when(planRepository.save(any(InsurancePlan.class)))
                .thenAnswer(invocation -> {
                    InsurancePlan plan = invocation.getArgument(0);
                    plan.setId(500L);
                    return plan;
                });

        when(planMapper.response(any(InsurancePlan.class)))
                .thenReturn(response);

        PlanResponse result = planService.create(100L, request);

        assertNotNull(result);
        assertEquals("MOTOR-BASIC", result.planCode());
        assertEquals(PlanStatus.DRAFT, result.status());

        verify(planRepository).save(any(InsurancePlan.class));

        verify(auditService).record(
                eq(500L),
                eq("PLAN_CREATED"),
                anyString(),
                isNull(),
                anyString()
        );
    }

    @Test
    void create_shouldRejectDuplicatePlanCode() {

        PlanRequest request = new PlanRequest(
                "MOTOR-BASIC",
                "Motor Basic Plan",
                "Basic motor plan"
        );

        when(productRepository.findById(100L))
                .thenReturn(Optional.of(product));

        when(planRepository.existsByProduct_IdAndPlanCode(
                100L, "MOTOR-BASIC"))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> planService.create(100L, request)
        );

        verify(planRepository, never()).save(any());
    }

    @Test
    void create_shouldThrowWhenProductDoesNotExist() {

        when(productRepository.findById(999L))
                .thenReturn(Optional.empty());

        PlanRequest request = new PlanRequest(
                "MOTOR-BASIC",
                "Motor Basic Plan",
                "Basic motor plan"
        );

        assertThrows(
                ResourceNotFoundException.class,
                () -> planService.create(999L, request)
        );

        verify(planRepository, never()).save(any());
    }

    @Test
    void create_shouldRejectInactiveProduct() {

        product.setStatus(ProductStatus.INACTIVE);

        when(productRepository.findById(100L))
                .thenReturn(Optional.of(product));

        PlanRequest request = new PlanRequest(
                "MOTOR-BASIC",
                "Motor Basic Plan",
                "Basic motor plan"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> planService.create(100L, request)
        );

        verify(planRepository, never()).save(any());
    }

    @Test
    void update_shouldUpdateDraftPlan() {

        InsurancePlan plan = new InsurancePlan();
        plan.setId(500L);
        plan.setProduct(product);
        plan.setPlanCode("MOTOR-OLD");
        plan.setPlanName("Old Motor Plan");
        plan.setStatus(PlanStatus.DRAFT);

        PlanUpdateRequest request = new PlanUpdateRequest(
                "MOTOR-NEW",
                "New Motor Plan",
                "Updated description"
        );

        when(planRepository.findByIdAndProduct_Id(500L, 100L))
                .thenReturn(Optional.of(plan));

        when(planRepository.existsByProduct_IdAndPlanCodeAndIdNot(
                100L, "MOTOR-NEW", 500L))
                .thenReturn(false);

        when(planRepository.save(any(InsurancePlan.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(planMapper.response(any(InsurancePlan.class)))
                .thenReturn(response);

        PlanResponse result = planService.update(100L, 500L, request);

        assertNotNull(result);
        assertEquals("MOTOR-NEW", plan.getPlanCode());
        assertEquals("New Motor Plan", plan.getPlanName());

        verify(auditService).record(
                eq(500L),
                eq("PLAN_UPDATED"),
                anyString(),
                anyString(),
                anyString()
        );
    }

    @Test
    void update_shouldRejectDuplicateCode() {

        InsurancePlan plan = new InsurancePlan();
        plan.setId(500L);
        plan.setProduct(product);
        plan.setPlanCode("MOTOR-OLD");
        plan.setStatus(PlanStatus.DRAFT);

        when(planRepository.findByIdAndProduct_Id(500L, 100L))
                .thenReturn(Optional.of(plan));

        when(planRepository.existsByProduct_IdAndPlanCodeAndIdNot(
                100L, "MOTOR-NEW", 500L))
                .thenReturn(true);

        PlanUpdateRequest request = new PlanUpdateRequest(
                "MOTOR-NEW",
                "New Motor Plan",
                "Updated description"
        );

        assertThrows(
                DuplicateResourceException.class,
                () -> planService.update(100L, 500L, request)
        );

        verify(planRepository, never()).save(any());
    }

    @Test
    void update_shouldRejectApprovedPlan() {

        InsurancePlan plan = new InsurancePlan();
        plan.setId(500L);
        plan.setProduct(product);
        plan.setStatus(PlanStatus.APPROVED);

        when(planRepository.findByIdAndProduct_Id(500L, 100L))
                .thenReturn(Optional.of(plan));

        PlanUpdateRequest request = new PlanUpdateRequest(
                "MOTOR-NEW",
                "New Motor Plan",
                "Updated description"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> planService.update(100L, 500L, request)
        );

        verify(planRepository, never()).save(any());
    }
    
    
    @Test
    void create_shouldRejectRejectedProduct() {

        product.setStatus(ProductStatus.REJECTED);

        when(productRepository.findById(100L))
                .thenReturn(Optional.of(product));

        PlanRequest request = new PlanRequest(
                "MOTOR-BASIC",
                "Motor Basic Plan",
                "Basic motor plan"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> planService.create(100L, request)
        );

        verify(planRepository, never()).save(any());
    }
    
    @Test
    void create_shouldNormalizePlanCode() {

        PlanRequest request = new PlanRequest(
                " motor-basic ",
                "Motor Basic Plan",
                "Basic motor plan"
        );

        when(productRepository.findById(100L))
                .thenReturn(Optional.of(product));

        when(planRepository.existsByProduct_IdAndPlanCode(
                100L, "MOTOR-BASIC"))
                .thenReturn(false);

        when(planRepository.save(any(InsurancePlan.class)))
                .thenAnswer(invocation -> {
                    InsurancePlan plan = invocation.getArgument(0);
                    plan.setId(500L);
                    return plan;
                });

        when(planMapper.response(any(InsurancePlan.class)))
                .thenReturn(response);

        planService.create(100L, request);

        verify(planRepository).save(argThat(plan ->
                "MOTOR-BASIC".equals(plan.getPlanCode())
        ));
    }
    
    @Test
    void update_shouldRejectActivePlan() {

        InsurancePlan plan = new InsurancePlan();
        plan.setId(500L);
        plan.setProduct(product);
        plan.setStatus(PlanStatus.ACTIVE);

        when(planRepository.findByIdAndProduct_Id(500L, 100L))
                .thenReturn(Optional.of(plan));

        PlanUpdateRequest request = new PlanUpdateRequest(
                "MOTOR-NEW",
                "New Motor Plan",
                "Updated description"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> planService.update(100L, 500L, request)
        );

        verify(planRepository, never()).save(any());
    }
    
    @Test
    void update_shouldThrowWhenPlanDoesNotExist() {

        when(planRepository.findByIdAndProduct_Id(500L, 100L))
                .thenReturn(Optional.empty());

        PlanUpdateRequest request = new PlanUpdateRequest(
                "MOTOR-NEW",
                "New Motor Plan",
                "Updated description"
        );

        assertThrows(
                ResourceNotFoundException.class,
                () -> planService.update(100L, 500L, request)
        );

        verify(planRepository, never()).save(any());
    }
    
    @Test
    void submitForApproval_shouldSubmitDraftPlan() {

        InsurancePlan plan = new InsurancePlan();
        plan.setId(500L);
        plan.setProduct(product);
        plan.setPlanCode("MOTOR-BASIC");
        plan.setStatus(PlanStatus.DRAFT);

        when(planRepository.findById(500L))
                .thenReturn(Optional.of(plan));

        when(planRepository.save(any(InsurancePlan.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(planMapper.response(any(InsurancePlan.class)))
                .thenReturn(response);

        PlanResponse result = planService.submitForApproval(500L);

        assertNotNull(result);
        assertEquals(PlanStatus.PENDING_APPROVAL, plan.getStatus());
        assertNotNull(plan.getSubmittedAt());

        verify(planRepository).save(plan);

        verify(auditService).record(
                eq(500L),
                eq("PLAN_SUBMITTED"),
                anyString(),
                anyString(),
                anyString()
        );
    }
    
    
}