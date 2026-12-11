
package com.ims.auth.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.ims.auth.entity.AppUser;
import com.ims.auth.enums.RoleName;
import com.ims.auth.repository.AppUserRepository;
import com.ims.auth.repository.RoleRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class BootstrapAdminRunner implements ApplicationRunner {

    private final AppUserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @Value("${IMS_BOOTSTRAP_ADMIN_NAME:}")
    private String adminName;

    @Value("${IMS_BOOTSTRAP_ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${IMS_BOOTSTRAP_ADMIN_PASSWORD:}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        // Check existing Super Admin
        if (userRepository.existsByRoles_Name(RoleName.SUPER_ADMIN)) {
            log.info("Super Admin already exists. Bootstrap skipped.");
            return;
        }

        boolean production = environment.acceptsProfiles(
                Profiles.of("prod", "production"));

        // Check bootstrap credentials
        if (!StringUtils.hasText(adminName)
                || !StringUtils.hasText(adminEmail)
                || !StringUtils.hasText(adminPassword)) {

            if (production) {
                throw new IllegalStateException(
                        "Super Admin bootstrap credentials are mandatory in production");
            }

            log.warn("Bootstrap credentials missing. Super Admin not created.");
            return;
        }

        // Find SUPER_ADMIN role
        var role = roleRepository.findByName(RoleName.SUPER_ADMIN)
                .orElseThrow(() -> new IllegalStateException(
                        "SUPER_ADMIN role not found in database"));

        // Create Super Admin
        AppUser admin = new AppUser();

        admin.setFullName(adminName.trim());
        admin.setEmail(adminEmail.trim().toLowerCase());
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setEnabled(true);
        admin.getRoles().add(role);

        userRepository.save(admin);

        log.info("Initial Super Admin created successfully.");
    }
}
