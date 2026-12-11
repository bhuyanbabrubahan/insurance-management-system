
package com.ims.product.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.product.dto.request.ProductApprovalRequest;
import com.ims.product.dto.response.ProductApprovalResponse;
import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ApprovalDecision;
import com.ims.product.enums.ProductAuditAction;
import com.ims.product.enums.ProductStatus;
import com.ims.product.repository.ProductRepository;
import com.ims.product.service.ProductApprovalService;
import com.ims.product.service.ProductAuditService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductApprovalServiceImpl
        implements ProductApprovalService {

    private final ProductRepository productRepository;

    // IMS-307: Product audit service
    private final ProductAuditService productAuditService;

    // IMS-306: Insurer submits product for approval

    @Override
    @Transactional
    public ProductApprovalResponse submitForApproval(
            Long insurerId,
            Long productId) {

        InsuranceProduct product =
                getProduct(insurerId, productId);

        // Only DRAFT and REJECTED products can be submitted
        if (product.getStatus() != ProductStatus.DRAFT
                && product.getStatus() != ProductStatus.REJECTED) {

            throw new IllegalArgumentException(
                    "Only DRAFT or REJECTED products "
                    + "can be submitted for approval"
            );
        }

        // Validate product effective dates
        if (product.getEffectiveFrom() == null
                || product.getEffectiveTo() == null
                || product.getEffectiveFrom()
                        .isAfter(product.getEffectiveTo())) {

            throw new IllegalArgumentException(
                    "Product effective dates are invalid"
            );
        }

        // Capture previous status before changing it
        ProductStatus oldStatus = product.getStatus();

        product.setStatus(ProductStatus.PENDING_APPROVAL);
        product.setSubmittedAt(Instant.now());

        // Clear the previous decision during resubmission
        product.setDecisionAt(null);
        product.setDecisionRemarks(null);

        InsuranceProduct savedProduct =
                productRepository.save(product);

        // IMS-307: Audit product submission
        productAuditService.record(
                savedProduct,
                ProductAuditAction.SUBMITTED_FOR_APPROVAL,
                "Product submitted for approval",
                Map.of("status", oldStatus.name()),
                Map.of(
                        "status",
                        ProductStatus.PENDING_APPROVAL.name()
                )
        );

        return toResponse(savedProduct);
    }

    // IMS-306: Super Admin approves or rejects product

    @Override
    @Transactional
    public ProductApprovalResponse makeApprovalDecision(
            Long insurerId,
            Long productId,
            ProductApprovalRequest request) {

        InsuranceProduct product =
                getProduct(insurerId, productId);

        if (request == null || request.decision() == null) {

            throw new IllegalArgumentException(
                    "Approval decision is required"
            );
        }

        // Only pending products can receive a decision
        if (product.getStatus()
                != ProductStatus.PENDING_APPROVAL) {

            throw new IllegalArgumentException(
                    "Only PENDING_APPROVAL products "
                    + "can receive an approval decision"
            );
        }

        String remarks = request.remarks() == null
                ? null
                : request.remarks().trim();

        // Rejection must contain remarks
        if (request.decision() == ApprovalDecision.REJECT
                && (remarks == null || remarks.isBlank())) {

            throw new IllegalArgumentException(
                    "Rejection remarks are mandatory"
            );
        }

        if (remarks != null && remarks.length() > 1000) {

            throw new IllegalArgumentException(
                    "Remarks cannot exceed 1000 characters"
            );
        }

        if (request.decision() == ApprovalDecision.APPROVE) {

            product.setStatus(ProductStatus.APPROVED);

        } else {

            product.setStatus(ProductStatus.REJECTED);
        }

        product.setDecisionAt(Instant.now());
        product.setDecisionRemarks(remarks);

        InsuranceProduct savedProduct =
                productRepository.save(product);

        // Select audit action according to decision
        ProductAuditAction action =
                request.decision() == ApprovalDecision.APPROVE
                        ? ProductAuditAction.PRODUCT_APPROVED
                        : ProductAuditAction.PRODUCT_REJECTED;

        // IMS-307: Audit approval/rejection decision
        productAuditService.record(
                savedProduct,
                action,
                request.remarks(),
                Map.of(
                        "status",
                        ProductStatus.PENDING_APPROVAL.name()
                ),
                Map.of(
                        "status",
                        savedProduct.getStatus().name()
                )
        );

        return toResponse(savedProduct);
    }

    // IMS-306: Super Admin pending approval queue

    @Override
    public List<ProductApprovalResponse> getPendingApprovals() {

        return productRepository
                .findByStatusOrderBySubmittedAtAsc(
                        ProductStatus.PENDING_APPROVAL
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Find product under requested insurer
    private InsuranceProduct getProduct(
            Long insurerId,
            Long productId) {

        return productRepository
                .findByIdAndInsurer_Id(
                        productId,
                        insurerId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with ID: "
                                + productId
                        )
                );
    }

    // Convert entity to approval response
    private ProductApprovalResponse toResponse(
            InsuranceProduct product) {

        return new ProductApprovalResponse(

                product.getId(),

                product.getInsurer().getId(),

                product.getInsurer().getCompanyName(),

                product.getProductName(),

                product.getProductCode(),

                product.getProductCategory(),

                product.getDescription(),

                product.getEffectiveFrom(),

                product.getEffectiveTo(),

                product.getStatus(),

                product.getSubmittedAt(),

                product.getDecisionAt(),

                product.getDecisionRemarks()
        );
    }
}
