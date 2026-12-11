
package com.ims.auth.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.ims.auth.dto.request.LoginRequest;
import com.ims.auth.dto.request.RefreshTokenRequest;
import com.ims.auth.dto.response.AuthResponse;
import com.ims.auth.entity.AppUser;
import com.ims.auth.entity.RefreshToken;
import com.ims.auth.entity.Role;
import com.ims.auth.enums.RoleName;
import com.ims.auth.repository.AppUserRepository;
import com.ims.auth.repository.RefreshTokenRepository;
import com.ims.auth.repository.RoleRepository;
import com.ims.auth.security.JwtService;
import com.ims.insurer.repository.InsurerRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private AppUserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private RefreshTokenRepository refreshRepository;

    @Mock
    private InsurerRepository insurerRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    private AppUser user;
    private Role role;

    private final String email = "admin@test.com";

    private final String rawRefreshToken =
            "test-refresh-token";

    @BeforeEach
    void setUp() {

        ReflectionTestUtils.setField(
                authService,
                "refreshExpiration",
                604800000L);

        user = mock(AppUser.class);
        role = mock(Role.class);
    }
    
	

	@Test
	void logout_shouldRejectSameRefreshToken_whenReusedAfterLogout() {
	
	    RefreshToken token = mock(RefreshToken.class);
	
	    AtomicBoolean revoked = new AtomicBoolean(false);
	
	    when(refreshRepository.findByTokenHash(
	            hashToken(rawRefreshToken)))
	            .thenReturn(Optional.of(token));
	
	    when(token.isRevoked())
	            .thenAnswer(inv -> revoked.get());
	
	    doAnswer(inv -> {
	        revoked.set(true);
	        return null;
	    }).when(token).setRevoked(true);
	
	    // Logout
	    authService.logout(
	            new RefreshTokenRequest(rawRefreshToken));
	
	    // Reuse same token after logout
	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> authService.refresh(
	                    new RefreshTokenRequest(rawRefreshToken)));
	
	    assertEquals(
	            HttpStatus.UNAUTHORIZED,
	            exception.getStatusCode());
	
	    verify(token).setRevoked(true);
	    verify(refreshRepository).save(token);
	}

	
	
	@Test
	void refresh_shouldRejectOldToken_whenReusedAfterRotation() {
	
	    mockEnabledUser();
	
	    RefreshToken oldToken = mock(RefreshToken.class);
	
	    AtomicBoolean revoked = new AtomicBoolean(false);
	
	    when(refreshRepository.findByTokenHash(
	            hashToken(rawRefreshToken)))
	            .thenReturn(
	                    Optional.of(oldToken),
	                    Optional.of(oldToken));
	
	    when(oldToken.isRevoked())
	            .thenAnswer(inv -> revoked.get());
	
	    doAnswer(inv -> {
	        revoked.set(true);
	        return null;
	    }).when(oldToken).setRevoked(true);
	
	    when(oldToken.getExpiresAt())
	            .thenReturn(Instant.now().plusSeconds(3600));
	
	    when(oldToken.getUser()).thenReturn(user);
	
	    when(jwtService.generateToken(
	            eq(1L),
	            eq(email),
	            isNull(),
	            anyList()))
	            .thenReturn("new-access-token");
	
	    // First refresh should succeed
	    AuthResponse firstResponse = authService.refresh(
	            new RefreshTokenRequest(rawRefreshToken));
	
	    assertNotNull(firstResponse);
	    assertNotNull(firstResponse.refreshToken());
	
	    // Old token reuse should return 401
	    ResponseStatusException exception = assertThrows(
	            ResponseStatusException.class,
	            () -> authService.refresh(
	                    new RefreshTokenRequest(rawRefreshToken)));
	
	    assertEquals(
	            HttpStatus.UNAUTHORIZED,
	            exception.getStatusCode());
	
	    verify(oldToken).setRevoked(true);
	
	    verify(refreshRepository, times(2))
	            .save(any(RefreshToken.class));
	}

	

	@Test
	void refresh_shouldAcceptNewToken_whenOldTokenWasRotated() {
	
	    mockEnabledUser();
	
	    RefreshToken oldToken = mock(RefreshToken.class);
	
	    AtomicBoolean oldRevoked = new AtomicBoolean(false);
	
	    when(refreshRepository.findByTokenHash(hashToken(rawRefreshToken)))
	            .thenReturn(Optional.of(oldToken));
	
	    when(oldToken.isRevoked())
	            .thenAnswer(inv -> oldRevoked.get());
	
	    doAnswer(inv -> {
	        oldRevoked.set(true);
	        return null;
	    }).when(oldToken).setRevoked(true);
	
	    when(oldToken.getExpiresAt())
	            .thenReturn(Instant.now().plusSeconds(3600));
	
	    when(oldToken.getUser()).thenReturn(user);
	
	    when(jwtService.generateToken(
	            eq(1L), eq(email), isNull(), anyList()))
	            .thenReturn("access-token-1", "access-token-2");
	
	    // First refresh
	    AuthResponse firstResponse = authService.refresh(
	            new RefreshTokenRequest(rawRefreshToken));
	
	    assertNotNull(firstResponse);
	    assertNotNull(firstResponse.refreshToken());
	
	    // New token hash must be found in repository
	    RefreshToken newToken = mock(RefreshToken.class);
	
	    when(refreshRepository.findByTokenHash(
	            hashToken(firstResponse.refreshToken())))
	            .thenReturn(Optional.of(newToken));
	
	    when(newToken.isRevoked()).thenReturn(false);
	
	    when(newToken.getExpiresAt())
	            .thenReturn(Instant.now().plusSeconds(3600));
	
	    when(newToken.getUser()).thenReturn(user);
	
	    // Second refresh using new token
	    AuthResponse secondResponse = authService.refresh(
	            new RefreshTokenRequest(firstResponse.refreshToken()));
	
	    assertNotNull(secondResponse);
	    assertNotNull(secondResponse.accessToken());
	    assertNotNull(secondResponse.refreshToken());
	
	    verify(oldToken).setRevoked(true);
	    verify(newToken).setRevoked(true);
	
	    verify(refreshRepository, times(4))
	            .save(any(RefreshToken.class));
	}


    // ================= HELPER METHODS =================

    private void mockEnabledUser() {

        when(user.getId()).thenReturn(1L);

        when(user.getEmail()).thenReturn(email);

        when(user.getInsurerId()).thenReturn(null);

        when(user.isEnabled()).thenReturn(true);

        when(role.getName())
                .thenReturn(RoleName.SUPER_ADMIN);

        when(user.getRoles())
                .thenReturn(Set.of(role));
    }

    private String hashToken(String token) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(
                    digest.digest(
                            token.getBytes(StandardCharsets.UTF_8)));

        } catch (Exception ex) {

            throw new IllegalStateException(
                    "Unable to hash token", ex);
        }
    }

    // ================= LOGIN TESTS =================

    @Test
    void login_shouldReturnAuthResponse_whenCredentialsAreValid() {

        mockEnabledUser();

        LoginRequest request = new LoginRequest(
                email,
                "password123");

        when(userRepository.findByEmailIgnoreCase(email))
                .thenReturn(Optional.of(user));

        when(jwtService.generateToken(
                eq(1L),
                eq(email),
                isNull(),
                anyList()))
                .thenReturn("test-access-token");

        var response = authService.login(request);

        assertNotNull(response);

        verify(authenticationManager).authenticate(
                any(UsernamePasswordAuthenticationToken.class));

        verify(userRepository)
                .findByEmailIgnoreCase(email);

        verify(refreshRepository)
                .save(any(RefreshToken.class));
    }

    @Test
    void login_shouldThrowUnauthorized_whenUserDoesNotExist() {

        LoginRequest request = new LoginRequest(
                email,
                "password123");

        when(userRepository.findByEmailIgnoreCase(email))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request));

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatusCode());

        verify(refreshRepository, never())
                .save(any(RefreshToken.class));
    }

    @Test
    void login_shouldThrowForbidden_whenUserIsDisabled() {

        LoginRequest request = new LoginRequest(
                email,
                "password123");

        when(userRepository.findByEmailIgnoreCase(email))
                .thenReturn(Optional.of(user));

        when(user.isEnabled()).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(request));

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatusCode());

        verify(refreshRepository, never())
                .save(any(RefreshToken.class));
    }

    // ================= REFRESH TESTS =================

    @Test
    void refresh_shouldReturnNewTokens_whenRefreshTokenIsValid() {

        mockEnabledUser();

        RefreshToken oldToken = mock(RefreshToken.class);

        when(refreshRepository.findByTokenHash(
                hashToken(rawRefreshToken)))
                .thenReturn(Optional.of(oldToken));

        when(oldToken.isRevoked()).thenReturn(false);

        when(oldToken.getExpiresAt())
                .thenReturn(Instant.now().plusSeconds(3600));

        when(oldToken.getUser()).thenReturn(user);

        when(jwtService.generateToken(
                eq(1L),
                eq(email),
                isNull(),
                anyList()))
                .thenReturn("new-access-token");

        var response = authService.refresh(
                new RefreshTokenRequest(rawRefreshToken));

        assertNotNull(response);

        verify(oldToken).setRevoked(true);

        // Old refresh token revoked
        verify(refreshRepository).save(oldToken);

        // New refresh token saved
        verify(refreshRepository, times(2))
                .save(any(RefreshToken.class));
    }

    @Test
    void refresh_shouldThrowUnauthorized_whenTokenDoesNotExist() {

        when(refreshRepository.findByTokenHash(
                hashToken(rawRefreshToken)))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.refresh(
                        new RefreshTokenRequest(rawRefreshToken)));

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatusCode());

        verify(refreshRepository, never())
                .save(any(RefreshToken.class));
    }

    @Test
    void refresh_shouldThrowUnauthorized_whenTokenIsRevoked() {

        RefreshToken oldToken = mock(RefreshToken.class);

        when(refreshRepository.findByTokenHash(
                hashToken(rawRefreshToken)))
                .thenReturn(Optional.of(oldToken));

        when(oldToken.isRevoked()).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.refresh(
                        new RefreshTokenRequest(rawRefreshToken)));

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatusCode());

        verify(refreshRepository, never())
                .save(any(RefreshToken.class));
    }

    @Test
    void refresh_shouldThrowUnauthorized_whenTokenIsExpired() {

        RefreshToken oldToken = mock(RefreshToken.class);

        when(refreshRepository.findByTokenHash(
                hashToken(rawRefreshToken)))
                .thenReturn(Optional.of(oldToken));

        when(oldToken.isRevoked()).thenReturn(false);

        when(oldToken.getExpiresAt())
                .thenReturn(Instant.now().minusSeconds(3600));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.refresh(
                        new RefreshTokenRequest(rawRefreshToken)));

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatusCode());

        verify(refreshRepository, never())
                .save(any(RefreshToken.class));
    }

    @Test
    void refresh_shouldThrowUnauthorized_whenUserIsDisabled() {

        RefreshToken oldToken = mock(RefreshToken.class);

        when(refreshRepository.findByTokenHash(
                hashToken(rawRefreshToken)))
                .thenReturn(Optional.of(oldToken));

        when(oldToken.isRevoked()).thenReturn(false);

        when(oldToken.getExpiresAt())
                .thenReturn(Instant.now().plusSeconds(3600));

        when(oldToken.getUser()).thenReturn(user);

        when(user.isEnabled()).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.refresh(
                        new RefreshTokenRequest(rawRefreshToken)));

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatusCode());

        verify(refreshRepository, never())
                .save(any(RefreshToken.class));
    }

    // ================= LOGOUT TESTS =================

    @Test
    void logout_shouldRevokeRefreshToken_whenTokenExists() {

        RefreshToken token = mock(RefreshToken.class);

        when(refreshRepository.findByTokenHash(
                hashToken(rawRefreshToken)))
                .thenReturn(Optional.of(token));

        authService.logout(
                new RefreshTokenRequest(rawRefreshToken));

        verify(token).setRevoked(true);

        verify(refreshRepository).save(token);
    }

    @Test
    void logout_shouldNotThrowException_whenTokenDoesNotExist() {

        when(refreshRepository.findByTokenHash(
                hashToken(rawRefreshToken)))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() ->
                authService.logout(
                        new RefreshTokenRequest(rawRefreshToken)));

        verify(refreshRepository, never())
                .save(any(RefreshToken.class));
    }
}
