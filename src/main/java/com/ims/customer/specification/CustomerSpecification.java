
package com.ims.customer.specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.ims.customer.entity.Customer;
import com.ims.customer.enums.CustomerStatus;
import com.ims.customer.enums.KycStatus;

import jakarta.persistence.criteria.Predicate;

public final class CustomerSpecification {

    private CustomerSpecification() {
    }

    public static Specification<Customer> search(
            Long insurerId,
            String keyword,
            String kycStatus,
            String customerStatus) {

        KycStatus parsedKyc = parseKyc(kycStatus);
        CustomerStatus parsedStatus = parseStatus(customerStatus);

        return (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            // Insurer filter is mandatory for insurer users.
            // Super Admin may search across all insurers.
            if (insurerId != null) {
                predicates.add(
                    cb.equal(root.get("insurerId"), insurerId)
                );
            }

            if (hasText(keyword)) {

                String value = "%"
                    + keyword.trim().toLowerCase(Locale.ROOT)
                    + "%";

                predicates.add(
                    cb.or(
                        cb.like(
                            cb.lower(root.get("customerCode")),
                            value
                        ),
                        cb.like(
                            cb.lower(root.get("fullName")),
                            value
                        ),
                        cb.like(
                            cb.lower(root.get("email")),
                            value
                        ),
                        cb.like(
                            cb.lower(root.get("phone")),
                            value
                        )
                    )
                );
            }

            if (parsedKyc != null) {
                predicates.add(
                    cb.equal(root.get("kycStatus"), parsedKyc)
                );
            }

            if (parsedStatus != null) {
                predicates.add(
                    cb.equal(root.get("status"), parsedStatus)
                );
            }

            return cb.and(
                predicates.toArray(new Predicate[0])
            );
        };
    }

    private static KycStatus parseKyc(String value) {

        if (!hasText(value)) {
            return null;
        }

        try {
            return KycStatus.valueOf(
                value.trim().toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                "Invalid KYC status: " + value
            );
        }
    }

    private static CustomerStatus parseStatus(String value) {

        if (!hasText(value)) {
            return null;
        }

        try {
            return CustomerStatus.valueOf(
                value.trim().toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                "Invalid customer status: " + value
            );
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
