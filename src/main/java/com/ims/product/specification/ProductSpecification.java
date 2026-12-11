package com.ims.product.specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.ims.product.entity.InsuranceProduct;
import com.ims.product.enums.ProductCategory;
import com.ims.product.enums.ProductStatus;

import jakarta.persistence.criteria.Predicate;

public final class ProductSpecification {

    private ProductSpecification() {
    }

    public static Specification<InsuranceProduct> withFilters(
            Long insurerId,
            String productName,
            String productCode,
            String category,
            String status) {

        return (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            // Insurer filter
            if (insurerId != null) {
                predicates.add(
                    cb.equal(
                        root.get("insurer").get("id"),
                        insurerId
                    )
                );
            }

            // Product name: partial, case-insensitive
            if (hasText(productName)) {
                predicates.add(
                    cb.like(
                        cb.lower(root.get("productName")),
                        "%" + productName.trim().toLowerCase(Locale.ROOT) + "%"
                    )
                );
            }

            // Product code: partial, case-insensitive
            if (hasText(productCode)) {
                predicates.add(
                    cb.like(
                        cb.lower(root.get("productCode")),
                        "%" + productCode.trim().toLowerCase(Locale.ROOT) + "%"
                    )
                );
            }

            // Category
            if (hasText(category)) {
                ProductCategory productCategory;

                try {
                    productCategory = ProductCategory.valueOf(
                        category.trim().toUpperCase(Locale.ROOT)
                    );
                } catch (IllegalArgumentException ex) {
                    throw new IllegalArgumentException(
                        "Invalid product category"
                    );
                }

                predicates.add(
                    cb.equal(root.get("productCategory"), productCategory)
                );
            }

            // Status
            if (hasText(status)) {
                ProductStatus productStatus;

                try {
                    productStatus = ProductStatus.valueOf(
                        status.trim().toUpperCase(Locale.ROOT)
                    );
                } catch (IllegalArgumentException ex) {
                    throw new IllegalArgumentException(
                        "Invalid product status"
                    );
                }

                predicates.add(
                    cb.equal(root.get("status"), productStatus)
                );
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
    
    
}