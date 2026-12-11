
package com.ims.insurer.specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import com.ims.insurer.entity.Insurer;
import com.ims.insurer.enums.InsurerStatus;

import jakarta.persistence.criteria.Predicate;

public class InsurerSpecification {

    private InsurerSpecification() {
    }

	
	public static Specification<Insurer> buildSearchSpecification(
	        String keyword,
	        String companyName,
	        String insurerCode,
	        String registrationNumber,
	        String status) {
	
	    // Validate status immediately, before creating Specification
	    InsurerStatus insurerStatus = null;
	
	    if (hasText(status)) {
	        try {
	            insurerStatus = InsurerStatus.valueOf(
	                status.trim().toUpperCase(Locale.ROOT)
	            );
	        } catch (IllegalArgumentException ex) {
	            throw new IllegalArgumentException(
	                "Invalid insurer status: " + status
	            );
	        }
	    }
	
	    final InsurerStatus finalStatus = insurerStatus;
	
	    return (root, query, criteriaBuilder) -> {
	
	        List<Predicate> predicates = new ArrayList<>();
	
	        if (hasText(keyword)) {
	            String searchValue = contains(keyword);
	
	            predicates.add(criteriaBuilder.or(
	                criteriaBuilder.like(
	                    criteriaBuilder.lower(root.get("companyName")),
	                    searchValue
	                ),
	                criteriaBuilder.like(
	                    criteriaBuilder.lower(root.get("insurerCode")),
	                    searchValue
	                ),
	                criteriaBuilder.like(
	                    criteriaBuilder.lower(root.get("registrationNumber")),
	                    searchValue
	                )
	            ));
	        }
	
	        if (hasText(companyName)) {
	            predicates.add(criteriaBuilder.like(
	                criteriaBuilder.lower(root.get("companyName")),
	                contains(companyName)
	            ));
	        }
	
	        if (hasText(insurerCode)) {
	            predicates.add(criteriaBuilder.like(
	                criteriaBuilder.lower(root.get("insurerCode")),
	                contains(insurerCode)
	            ));
	        }
	
	        if (hasText(registrationNumber)) {
	            predicates.add(criteriaBuilder.like(
	                criteriaBuilder.lower(root.get("registrationNumber")),
	                contains(registrationNumber)
	            ));
	        }
	
	        if (finalStatus != null) {
	            predicates.add(criteriaBuilder.equal(
	                root.get("status"),
	                finalStatus
	            ));
	        }
	
	        return criteriaBuilder.and(
	            predicates.toArray(new Predicate[0])
	        );
	    };
	}


    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static String contains(String value) {
        return "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
