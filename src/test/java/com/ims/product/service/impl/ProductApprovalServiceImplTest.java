
package com.ims.product.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.insurer.entity.Insurer;
import com.ims.product.dto.request.ProductApprovalRequest;
import com.ims.product.dto.response.ProductApprovalResponse;
import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ApprovalDecision;
import com.ims.product.enums.ProductCategory;
import com.ims.product.enums.ProductStatus;
import com.ims.product.repository.ProductRepository;
import com.ims.product.service.ProductAuditService;

@ExtendWith(MockitoExtension.class)
class ProductApprovalServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductAuditService productAuditService;
    
    @InjectMocks
    private ProductApprovalServiceImpl approvalService;

    private InsuranceProduct product;

    private Insurer insurer;

    private static final Long INSURER_ID = 1L;
    private static final Long PRODUCT_ID = 1L;

    @BeforeEach
    void setUp() {

        insurer = new Insurer();
        insurer.setId(INSURER_ID);
        insurer.setCompanyName("ABC Insurance");

        product = new InsuranceProduct();
        product.setId(PRODUCT_ID);
        product.setInsurer(insurer);
        product.setProductName("Motor Insurance");
        product.setProductCode("MOTOR-001");
        product.setProductCategory(ProductCategory.MOTOR);
        product.setEffectiveFrom(LocalDate.now().minusDays(1));
        product.setEffectiveTo(LocalDate.now().plusYears(1));
        product.setStatus(ProductStatus.DRAFT);
    }

    @Test
    void shouldSubmitDraftProductForApproval() {

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        ProductApprovalResponse response =
                approvalService.submitForApproval(
                        INSURER_ID,
                        PRODUCT_ID
                );

        assertEquals(
                ProductStatus.PENDING_APPROVAL,
                response.status()
        );

        assertNotNull(response.submittedAt());
        assertNull(response.decisionAt());

        verify(productRepository).save(product);
    }

    @Test
    void shouldResubmitRejectedProduct() {

        product.setStatus(ProductStatus.REJECTED);
        product.setDecisionRemarks("Please correct details");
        product.setDecisionAt(Instant.now());

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        ProductApprovalResponse response =
                approvalService.submitForApproval(
                        INSURER_ID,
                        PRODUCT_ID
                );

        assertEquals(
                ProductStatus.PENDING_APPROVAL,
                response.status()
        );

        assertNull(response.decisionAt());
        assertNull(response.decisionRemarks());
    }

    @Test
    void shouldNotSubmitAlreadyPendingProduct() {

        product.setStatus(ProductStatus.PENDING_APPROVAL);

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        assertThrows(
                IllegalArgumentException.class,
                () -> approvalService.submitForApproval(
                        INSURER_ID,
                        PRODUCT_ID
                )
        );

        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvalidEffectiveDates() {

        product.setEffectiveFrom(LocalDate.now().plusDays(10));
        product.setEffectiveTo(LocalDate.now());

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        assertThrows(
                IllegalArgumentException.class,
                () -> approvalService.submitForApproval(
                        INSURER_ID,
                        PRODUCT_ID
                )
        );

        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldApprovePendingProduct() {

        product.setStatus(ProductStatus.PENDING_APPROVAL);
        product.setSubmittedAt(Instant.now());

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        ProductApprovalRequest request =
                new ProductApprovalRequest(
                        ApprovalDecision.APPROVE,
                        "Product details verified"
                );

        ProductApprovalResponse response =
                approvalService.makeApprovalDecision(
                        INSURER_ID,
                        PRODUCT_ID,
                        request
                );

        assertEquals(
                ProductStatus.APPROVED,
                response.status()
        );

        assertNotNull(response.decisionAt());
        assertEquals(
                "Product details verified",
                response.decisionRemarks()
        );
    }

    @Test
    void shouldRejectPendingProductWithRemarks() {

        product.setStatus(ProductStatus.PENDING_APPROVAL);

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        ProductApprovalRequest request =
                new ProductApprovalRequest(
                        ApprovalDecision.REJECT,
                        "Product brochure needs correction"
                );

        ProductApprovalResponse response =
                approvalService.makeApprovalDecision(
                        INSURER_ID,
                        PRODUCT_ID,
                        request
                );

        assertEquals(
                ProductStatus.REJECTED,
                response.status()
        );

        assertEquals(
                "Product brochure needs correction",
                response.decisionRemarks()
        );

        assertNotNull(response.decisionAt());
    }

    @Test
    void shouldNotRejectWithoutRemarks() {

        product.setStatus(ProductStatus.PENDING_APPROVAL);

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        ProductApprovalRequest request =
                new ProductApprovalRequest(
                        ApprovalDecision.REJECT,
                        " "
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> approvalService.makeApprovalDecision(
                        INSURER_ID,
                        PRODUCT_ID,
                        request
                )
        );

        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldNotApproveNonPendingProduct() {

        product.setStatus(ProductStatus.DRAFT);

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.of(product));

        ProductApprovalRequest request =
                new ProductApprovalRequest(
                        ApprovalDecision.APPROVE,
                        "Verified"
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> approvalService.makeApprovalDecision(
                        INSURER_ID,
                        PRODUCT_ID,
                        request
                )
        );

        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldReturnPendingApprovalQueue() {

        product.setStatus(ProductStatus.PENDING_APPROVAL);
        product.setSubmittedAt(Instant.now());

        when(productRepository
                .findByStatusOrderBySubmittedAtAsc(
                        ProductStatus.PENDING_APPROVAL
                )).thenReturn(List.of(product));

        List<ProductApprovalResponse> response =
                approvalService.getPendingApprovals();

        assertEquals(1, response.size());

        assertEquals(
                ProductStatus.PENDING_APPROVAL,
                response.get(0).status()
        );
    }

    @Test
    void shouldThrowWhenProductDoesNotBelongToInsurer() {

        when(productRepository.findByIdAndInsurer_Id(
                PRODUCT_ID, INSURER_ID
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> approvalService.submitForApproval(
                        INSURER_ID,
                        PRODUCT_ID
                )
        );
    }
}
