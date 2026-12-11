package com.ims.product.service.impl;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ims.auth.security.CustomUserDetails;
import com.ims.common.exception.ResourceNotFoundException;
import com.ims.product.dto.response.ProductAuditPageResponse;
import com.ims.product.dto.response.ProductAuditResponse;
import com.ims.product.entity.InsuranceProduct;
import com.ims.product.entity.ProductAuditLog;
import com.ims.product.enums.ProductAuditAction;
import com.ims.product.repository.ProductAuditLogRepository;
import com.ims.product.repository.ProductRepository;
import com.ims.product.service.ProductAuditService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductAuditServiceImpl implements ProductAuditService {

    private final ProductAuditLogRepository auditRepository;

    private final ProductRepository productRepository;

    private final ObjectMapper objectMapper;

    /*
     * MANDATORY means audit records participate in the same database
     * transaction as the product operation.
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(
            InsuranceProduct product,
            ProductAuditAction action,
            String details,
            Map<String, Object> oldValues,
            Map<String, Object> newValues) {

        ProductAuditLog audit = new ProductAuditLog();

        audit.setProductId(product.getId());
        audit.setInsurerId(product.getInsurer().getId());
        audit.setActorId(getCurrentActorId());
        audit.setAction(action);
        audit.setDetails(details);
        audit.setOldValues(toJson(oldValues));
        audit.setNewValues(toJson(newValues));

        auditRepository.save(audit);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductAuditPageResponse getProductAuditHistory(
            Long productId,
            String action,
            int page,
            int size) {

        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("Invalid product ID");
        }

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100"
            );
        }

        InsuranceProduct product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with ID: " + productId
                        )
                );

        validateProductOwnership(product);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        Page<ProductAuditLog> auditPage;

        if (action == null || action.trim().isEmpty()) {

            auditPage = auditRepository.findByProductId(
                    productId,
                    pageable
            );

        } else {

            ProductAuditAction auditAction;

            try {
                auditAction = ProductAuditAction.valueOf(
                        action.trim().toUpperCase()
                );
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(
                        "Invalid product audit action: " + action
                );
            }

            auditPage = auditRepository.findByProductIdAndAction(
                    productId,
                    auditAction,
                    pageable
            );
        }

        List<ProductAuditResponse> content =
                auditPage.getContent()
                        .stream()
                        .map(this::toResponse)
                        .toList();

        return new ProductAuditPageResponse(
                content,
                auditPage.getNumber(),
                auditPage.getSize(),
                auditPage.getTotalElements(),
                auditPage.getTotalPages(),
                auditPage.isLast()
        );
    }

    private void validateProductOwnership(InsuranceProduct product) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException(
                    "Authentication required"
            );
        }

        boolean superAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_SUPER_ADMIN")
                );

        if (superAdmin) {
            return;
        }

        Object principal = authentication.getPrincipal();

        if (!(principal instanceof CustomUserDetails userDetails)) {
            throw new AccessDeniedException("Invalid authenticated user");
        }

        Long userInsurerId = userDetails.getInsurerId();

        if (userInsurerId == null
                || !userInsurerId.equals(product.getInsurer().getId())) {

            throw new AccessDeniedException(
                    "You cannot view another insurer's product audit history"
            );
        }
    }

    private Long getCurrentActorId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof CustomUserDetails userDetails) {
            return userDetails.getId();
        }

        // Null is reserved for system/background operations.
        return null;
    }

    private String toJson(Map<String, Object> values) {

        if (values == null || values.isEmpty()) {
            return null;
        }

        try {
            return objectMapper.writeValueAsString(values);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Unable to serialize product audit data",
                    ex
            );
        }
    }

    private ProductAuditResponse toResponse(ProductAuditLog audit) {

        return new ProductAuditResponse(
                audit.getId(),
                audit.getProductId(),
                audit.getInsurerId(),
                audit.getActorId(),
                audit.getAction(),
                audit.getDetails(),
                audit.getOldValues(),
                audit.getNewValues(),
                audit.getCreatedAt()
        );
    }
}