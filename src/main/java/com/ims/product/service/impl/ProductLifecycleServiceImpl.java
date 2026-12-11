
package com.ims.product.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ims.common.exception.ResourceNotFoundException;
import com.ims.product.dto.response.ProductLifecycleResponse;
import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ProductAuditAction;
import com.ims.product.enums.ProductStatus;
import com.ims.product.repository.ProductRepository;
import com.ims.product.service.ProductActivePlanChecker;
import com.ims.product.service.ProductAuditService;
import com.ims.product.service.ProductLifecycleService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductLifecycleServiceImpl
        implements ProductLifecycleService {

    private final ProductRepository productRepository;

    private final ProductActivePlanChecker activePlanChecker;

    private final ProductAuditService productAuditService;

    @Override
    @Transactional
    public ProductLifecycleResponse activateProduct(Long productId) {

        InsuranceProduct product = findProduct(productId);

        // Only an approved product can be activated.
        if (product.getStatus() != ProductStatus.APPROVED) {
            throw new IllegalArgumentException(
                    "Only APPROVED products can be activated"
            );
        }

        LocalDate today = LocalDate.now();

        // Product must be inside its configured validity period.
        if (today.isBefore(product.getEffectiveFrom())) {
            throw new IllegalArgumentException(
                    "Product cannot be activated before its effective-from date"
            );
        }

        if (today.isAfter(product.getEffectiveTo())) {
            throw new IllegalArgumentException(
                    "Expired product cannot be activated"
            );
        }

        // Capture old status before changing it.
        ProductStatus oldStatus = product.getStatus();

        product.setStatus(ProductStatus.ACTIVE);
        product.setActivatedAt(Instant.now());
        product.setDeactivatedAt(null);

        InsuranceProduct saved = productRepository.save(product);

        // IMS-307: Record product activation audit.
        productAuditService.record(
                saved,
                ProductAuditAction.PRODUCT_ACTIVATED,
                "Product activated successfully",
                Map.of("status", oldStatus.name()),
                Map.of("status", ProductStatus.ACTIVE.name())
        );

        return toResponse(saved);
    }

    @Override
    @Transactional
    public ProductLifecycleResponse deactivateProduct(
            Long productId,
            String remarks) {

        InsuranceProduct product = findProduct(productId);

        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Only ACTIVE products can be deactivated"
            );
        }

        if (remarks == null || remarks.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Deactivation remarks are required"
            );
        }

        if (remarks.trim().length() > 1000) {
            throw new IllegalArgumentException(
                    "Deactivation remarks cannot exceed 1000 characters"
            );
        }

        // Prevent parent product deactivation while child plans are active.
        if (activePlanChecker.hasActivePlans(productId)) {
            throw new IllegalArgumentException(
                    "Product cannot be deactivated while active plans exist. "
                    + "Deactivate its plans first."
            );
        }

        product.setStatus(ProductStatus.INACTIVE);
        product.setDeactivatedAt(Instant.now());

        InsuranceProduct saved = productRepository.save(product);

        // IMS-307: Record product deactivation audit.
        productAuditService.record(
                saved,
                ProductAuditAction.PRODUCT_DEACTIVATED,
                "Product deactivated. Reason: " + remarks.trim(),
                Map.of("status", ProductStatus.ACTIVE.name()),
                Map.of("status", ProductStatus.INACTIVE.name())
        );

        return toResponse(saved);
    }

    private InsuranceProduct findProduct(Long productId) {

        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("Invalid product ID");
        }

        return productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with ID: " + productId
                        )
                );
    }

    private ProductLifecycleResponse toResponse(
            InsuranceProduct product) {

        return new ProductLifecycleResponse(
                product.getId(),
                product.getInsurer().getId(),
                product.getProductName(),
                product.getProductCode(),
                product.getProductCategory(),
                product.getEffectiveFrom(),
                product.getEffectiveTo(),
                product.getStatus(),
                product.getActivatedAt(),
                product.getDeactivatedAt()
        );
    }
}
