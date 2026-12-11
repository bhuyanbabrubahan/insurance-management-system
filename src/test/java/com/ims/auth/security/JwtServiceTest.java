
package com.ims.auth.security;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Base64;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.ExpiredJwtException;

class JwtServiceTest {

    private JwtService jwtService;

    private static final String SECRET =
            Base64.getEncoder().encodeToString(new byte[32]);

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 900000L);
    }

    @Test
    void generateToken_shouldReturnValidToken() {

        String token = jwtService.generateToken(
                1L,
                "admin@test.com",
                null,
                List.of("SUPER_ADMIN"));

        assertNotNull(token);

        assertTrue(jwtService.isTokenValid(
                token, "admin@test.com"));
    }

    @Test
    void isTokenValid_shouldRejectDifferentEmail() {

        String token = jwtService.generateToken(
                1L,
                "admin@test.com",
                null,
                List.of("SUPER_ADMIN"));

        assertFalse(jwtService.isTokenValid(
                token, "other@test.com"));
    }

    @Test
    void extractClaims_shouldReturnCorrectClaims() {

        String token = jwtService.generateToken(
                1L,
                "admin@test.com",
                null,
                List.of("SUPER_ADMIN"));

        var claims = jwtService.extractClaims(token);

        assertEquals("admin@test.com", claims.getSubject());
        assertEquals(1, ((Number) claims.get("uid")).intValue());
        assertEquals(
                List.of("SUPER_ADMIN"),
                claims.get("roles"));
    }

    @Test
    void extractClaims_shouldRejectInvalidToken() {

        assertThrows(
                JwtException.class,
                () -> jwtService.extractClaims("invalid.jwt.token"));
    }

    @Test
    void isTokenValid_shouldRejectExpiredToken() {

        JwtService expiredJwtService =
                new JwtService(SECRET, -1000L);

        String token = expiredJwtService.generateToken(
                1L,
                "admin@test.com",
                null,
                List.of("SUPER_ADMIN"));

        assertThrows(
                ExpiredJwtException.class,
                () -> jwtService.isTokenValid(
                        token, "admin@test.com"));
    }

    @Test
    void extractClaims_shouldRejectTokenSignedWithDifferentSecret() {

        JwtService anotherJwtService = new JwtService(
                Base64.getEncoder().encodeToString(
                        new byte[32].clone()),
                900000L);

        // Use a different signing key
        byte[] differentKey = new byte[32];
        differentKey[0] = 1;

        anotherJwtService = new JwtService(
                Base64.getEncoder().encodeToString(differentKey),
                900000L);

        String token = jwtService.generateToken(
                1L,
                "admin@test.com",
                null,
                List.of("SUPER_ADMIN"));

        JwtService finalAnotherJwtService = anotherJwtService;

        assertThrows(
                JwtException.class,
                () -> finalAnotherJwtService.extractClaims(token));
    }
}
