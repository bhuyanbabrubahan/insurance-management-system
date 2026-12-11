package com.ims.common.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.ims.auth.security.CustomUserDetails;
import com.ims.plan.entity.InsurancePlan;
import com.ims.product.entity.InsuranceProduct;

@Component
public class ResourceOwnershipGuard {

    private Authentication currentAuthentication() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                        instanceof CustomUserDetails)) {

            throw new AuthenticationCredentialsNotFoundException(
                    "User is not authenticated"
            );
        }

        return authentication;
    }

    private CustomUserDetails currentUser() {
        return (CustomUserDetails) currentAuthentication().getPrincipal();
    }

    public Long currentUserId() {
        return currentUser().getId();
    }

    public boolean isSuperAdmin() {

        return currentAuthentication()
                .getAuthorities()
                .stream()
                .anyMatch(authority ->
                        "ROLE_SUPER_ADMIN".equals(authority.getAuthority()));
    }

    public Long currentInsurerId() {

        Long insurerId = currentUser().getInsurerId();

        if (insurerId == null) {
            throw new AccessDeniedException(
                "User is not associated with an insurer"
            );
        }

        return insurerId;
    }

    public void assertProductAccess(InsuranceProduct product) {

        if (product == null) {
            throw new AccessDeniedException("Product access denied");
        }

        // Super Admin can access every insurer's product.
        if (isSuperAdmin()) {
            return;
        }

        Long insurerId = currentInsurerId();

        if (product.getInsurer() == null
                || product.getInsurer().getId() == null
                || !insurerId.equals(product.getInsurer().getId())) {

            throw new AccessDeniedException(
                    "You are not authorized to access this product"
            );
        }
    }

    public void assertPlanAccess(InsurancePlan plan) {

        if (plan == null || plan.getProduct() == null) {
            throw new AccessDeniedException("Plan access denied");
        }

        assertProductAccess(plan.getProduct());
    }
}