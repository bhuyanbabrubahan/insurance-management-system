
package com.ims.auth.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ims.auth.dto.request.*;
import com.ims.auth.dto.response.AuthResponse;
import com.ims.auth.entity.*;
import com.ims.auth.enums.RoleName;
import com.ims.auth.repository.*;
import com.ims.auth.security.JwtService;
import com.ims.insurer.repository.InsurerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements com.ims.auth.service.AuthService {

    private final AppUserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshRepository;
    private final InsurerRepository insurerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Value("${app.jwt.refresh-token-expiration-ms}")
    private long refreshExpiration;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public AuthResponse login(LoginRequest request) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email(), request.password()));

        AppUser user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!user.isEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "User account is disabled");
        }

        return createAuthResponse(user);
    }

    @Override
    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {

        String hash = hashToken(request.refreshToken());

        RefreshToken oldToken = refreshRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (oldToken.isRevoked()
                || oldToken.getExpiresAt().isBefore(Instant.now())
                || !oldToken.getUser().isEnabled()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Refresh token expired or revoked");
        }

        oldToken.setRevoked(true);
        refreshRepository.save(oldToken);

        return createAuthResponse(oldToken.getUser());
    }

    @Override
    @Transactional
    public void logout(RefreshTokenRequest request) {

        String hash = hashToken(request.refreshToken());

        refreshRepository.findByTokenHash(hash).ifPresent(token -> {
            token.setRevoked(true);
            refreshRepository.save(token);
        });
    }

    @Override
    @Transactional
    public Long createUser(CreateUserRequest request) {

        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email already registered");
        }

        if (request.role() == RoleName.INSURER) {
            if (request.insurerId() == null ||
                    !insurerRepository.existsById(request.insurerId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Valid insurerId is required for INSURER role");
            }
        } else if (request.insurerId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "SUPER_ADMIN cannot be linked to an insurer");
        }

        Role role = roleRepository.findByName(request.role())
                .orElseThrow(() -> new IllegalStateException(
                        "Role migration data missing"));

        AppUser user = new AppUser();
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setInsurerId(request.insurerId());
        user.setEnabled(true);
        user.getRoles().add(role);

        return userRepository.save(user).getId();
    }

    private AuthResponse createAuthResponse(AppUser user) {

        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .toList();

        String accessToken = jwtService.generateToken(
                user.getId(),
                user.getEmail(),
                user.getInsurerId(),
                roles);

        String refreshToken = generateRefreshToken();

        RefreshToken entity = new RefreshToken();
        entity.setUser(user);
        entity.setTokenHash(hashToken(refreshToken));
        entity.setExpiresAt(Instant.now().plusMillis(refreshExpiration));

        refreshRepository.save(entity);

        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                900,
                user.getId(),
                user.getEmail(),
                user.getInsurerId(),
                roles);
    }

    private String generateRefreshToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to hash refresh token", ex);
        }
    }
}
