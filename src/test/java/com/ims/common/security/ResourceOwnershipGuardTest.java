package com.ims.common.security;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.ims.auth.entity.AppUser;
import com.ims.auth.entity.Role;
import com.ims.auth.enums.RoleName;
import com.ims.auth.security.CustomUserDetails;
import com.ims.insurer.entity.Insurer;
import com.ims.plan.entity.InsurancePlan;
import com.ims.product.entity.InsuranceProduct;

class ResourceOwnershipGuardTest {

    private ResourceOwnershipGuard guard;

    @BeforeEach
    void setUp() {
        guard = new ResourceOwnershipGuard();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticate(
            Long userId,
            Long insurerId,
            RoleName roleName) {

        AppUser user = new AppUser();
        user.setId(userId);
        user.setInsurerId(insurerId);
        user.setEmail("test@example.com");
        user.setPassword("password");
        user.setEnabled(true);

        Role role = new Role();
        role.setName(roleName);

        user.getRoles().add(role);

        CustomUserDetails details = new CustomUserDetails(user);

        var authentication =
                new UsernamePasswordAuthenticationToken(
                        details,
                        null,
                        details.getAuthorities()
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    private InsuranceProduct productOwnedBy(Long insurerId) {

        Insurer insurer = new Insurer();
        insurer.setId(insurerId);

        InsuranceProduct product = new InsuranceProduct();
        product.setId(100L);
        product.setInsurer(insurer);

        return product;
    }

    @Test
    void currentUserId_shouldReturnAuthenticatedUserId() {

        authenticate(10L, 20L, RoleName.INSURER);

        assertEquals(10L, guard.currentUserId());
    }

    @Test
    void currentInsurerId_shouldReturnAuthenticatedInsurerId() {

        authenticate(10L, 20L, RoleName.INSURER);

        assertEquals(20L, guard.currentInsurerId());
    }
    
    @Test
    void currentInsurerId_shouldThrowWhenInsurerIdIsNull() {

        authenticate(10L, null, RoleName.INSURER);

        assertThrows(
                AccessDeniedException.class,
                () -> guard.currentInsurerId()
        );
    }
    
    @Test
    void currentUserId_shouldThrowWhenUnauthenticated() {

        assertThrows(
                AuthenticationCredentialsNotFoundException.class,
                () -> guard.currentUserId()
        );
    }

    @Test
    void assertProductAccess_shouldAllowSameInsurer() {

        authenticate(10L, 20L, RoleName.INSURER);

        InsuranceProduct product = productOwnedBy(20L);

        assertDoesNotThrow(
                () -> guard.assertProductAccess(product)
        );
    }

    @Test
    void assertProductAccess_shouldRejectDifferentInsurer() {

        authenticate(10L, 20L, RoleName.INSURER);

        InsuranceProduct product = productOwnedBy(30L);

        assertThrows(
                AccessDeniedException.class,
                () -> guard.assertProductAccess(product)
        );
    }

    @Test
    void assertProductAccess_shouldAllowSuperAdminWithoutInsurerId() {

        authenticate(1L, null, RoleName.SUPER_ADMIN);

        InsuranceProduct product = productOwnedBy(30L);

        assertDoesNotThrow(
                () -> guard.assertProductAccess(product)
        );
    }

    @Test
    void assertProductAccess_shouldRejectNullProduct() {

        authenticate(10L, 20L, RoleName.INSURER);

        assertThrows(
                AccessDeniedException.class,
                () -> guard.assertProductAccess(null)
        );
    }

    @Test
    void assertPlanAccess_shouldAllowOwner() {

        authenticate(10L, 20L, RoleName.INSURER);

        InsurancePlan plan = new InsurancePlan();
        plan.setProduct(productOwnedBy(20L));

        assertDoesNotThrow(
                () -> guard.assertPlanAccess(plan)
        );
    }

    @Test
    void assertPlanAccess_shouldRejectOtherInsurer() {

        authenticate(10L, 20L, RoleName.INSURER);

        InsurancePlan plan = new InsurancePlan();
        plan.setProduct(productOwnedBy(30L));

        assertThrows(
                AccessDeniedException.class,
                () -> guard.assertPlanAccess(plan)
        );
    }

    @Test
    void assertPlanAccess_shouldRejectNullPlan() {

        authenticate(10L, 20L, RoleName.INSURER);

        assertThrows(
                AccessDeniedException.class,
                () -> guard.assertPlanAccess(null)
        );
    }

    @Test
    void assertPlanAccess_shouldRejectPlanWithoutProduct() {

        authenticate(10L, 20L, RoleName.INSURER);

        InsurancePlan plan = new InsurancePlan();

        assertThrows(
                AccessDeniedException.class,
                () -> guard.assertPlanAccess(plan)
        );
    }
}