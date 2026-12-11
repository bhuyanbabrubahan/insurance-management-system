package com.ims.plan.specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.ims.plan.entity.InsurancePlan;
import com.ims.plan.enums.PlanStatus;

import jakarta.persistence.criteria.Predicate;

public final class PlanSpecification {

    private PlanSpecification() {}

    public static Specification<InsurancePlan> filters(
            Long productId,
            String planName,
            String planCode,
            PlanStatus status) {

        return (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (productId != null) {
                predicates.add(
                    cb.equal(root.get("product").get("id"), productId)
                );
            }

            if (planName != null && !planName.isBlank()) {
                predicates.add(
                    cb.like(
                        cb.lower(root.get("planName")),
                        "%" + planName.trim().toLowerCase(Locale.ROOT) + "%"
                    )
                );
            }

            if (planCode != null && !planCode.isBlank()) {
                predicates.add(
                    cb.like(
                        cb.lower(root.get("planCode")),
                        "%" + planCode.trim().toLowerCase(Locale.ROOT) + "%"
                    )
                );
            }

            if (status != null) {
                predicates.add(
                    cb.equal(root.get("status"), status)
                );
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}