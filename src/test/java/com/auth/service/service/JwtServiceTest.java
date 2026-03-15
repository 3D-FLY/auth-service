package com.auth.service.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private UserDetails userDetails;
    private String secretKey;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();

        // Set up secret key (same as in application.properties for testing)
        secretKey = "mySecretKeyForJWTTokenGenerationThatIsLongEnoughAndSecure123456789";
        ReflectionTestUtils.setField(jwtService, "jwtSecret", secretKey);
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 1800000L);
        ReflectionTestUtils.setField(jwtService, "refreshExpiration", 604800000L);

        userDetails = User.builder()
                .username("test@example.com")
                .password("password")
                .authorities(new ArrayList<>())
                .build();
    }

    @Test
    void shouldGenerateToken() {
        // When
        String token = jwtService.generateToken(userDetails);

        // Then
        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();
        assertThat(jwtService.extractUsername(token)).isEqualTo("test@example.com");
    }

    @Test
    void shouldGenerateTokenWithExtraClaims() {
        // Given
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("role", "SELLER");
        extraClaims.put("userId", 1L);

        // When
        String token = jwtService.generateToken(extraClaims, userDetails);

        // Then
        assertThat(token).isNotNull();
        assertThat(jwtService.extractUsername(token)).isEqualTo("test@example.com");
    }

    @Test
    void shouldGenerateTokenWithFingerprint() {
        // When
        String token = jwtService.generateTokenWithFingerprint(userDetails, "device-fingerprint");

        // Then
        assertThat(token).isNotNull();
        assertThat(jwtService.extractFingerprint(token)).isEqualTo("device-fingerprint");
    }

    @Test
    void shouldGenerateRefreshToken() {
        // When
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        // Then
        assertThat(refreshToken).isNotNull();
        assertThat(jwtService.extractUsername(refreshToken)).isEqualTo("test@example.com");
    }

    @Test
    void shouldExtractUsername() {
        // Given
        String token = jwtService.generateToken(userDetails);

        // When
        String username = jwtService.extractUsername(token);

        // Then
        assertThat(username).isEqualTo("test@example.com");
    }

    @Test
    void shouldExtractFingerprint() {
        // Given
        String token = jwtService.generateTokenWithFingerprint(userDetails, "my-fingerprint");

        // When
        String fingerprint = jwtService.extractFingerprint(token);

        // Then
        assertThat(fingerprint).isEqualTo("my-fingerprint");
    }

    @Test
    void shouldValidateToken() {
        // Given
        String token = jwtService.generateToken(userDetails);

        // When
        boolean isValid = jwtService.isTokenValid(token, userDetails);

        // Then
        assertThat(isValid).isTrue();
    }

    @Test
    void shouldRejectTokenForDifferentUser() {
        // Given
        String token = jwtService.generateToken(userDetails);
        UserDetails differentUser = User.builder()
                .username("different@example.com")
                .password("password")
                .authorities(new ArrayList<>())
                .build();

        // When
        boolean isValid = jwtService.isTokenValid(token, differentUser);

        // Then
        assertThat(isValid).isFalse();
    }

    // TODO: Fix this timing-sensitive test
    // @Test
    // void shouldDetectExpiredToken() throws InterruptedException {
    // }

    @Test
    void shouldExtractExpiration() {
        // Given
        String token = jwtService.generateToken(userDetails);

        // When
        Date expiration = jwtService.extractClaim(token, claims -> claims.getExpiration());

        // Then
        assertThat(expiration).isAfter(new Date());
    }

    @Test
    void shouldExtractAllClaims() {
        // Given
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("role", "SELLER");
        String token = jwtService.generateToken(extraClaims, userDetails);

        // When
        Claims claims = jwtService.extractAllClaims(token);

        // Then
        assertThat(claims).isNotNull();
        assertThat(claims.getSubject()).isEqualTo("test@example.com");
        assertThat(claims.get("role")).isEqualTo("SELLER");
    }

    @Test
    void shouldExtractUsernameIgnoringExpiration() {
        // Given
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 1L);
        String token = jwtService.generateToken(userDetails);

        // When
        String username = jwtService.extractUsernameIgnoringExpiration(token);

        // Then
        assertThat(username).isEqualTo("test@example.com");
    }

    @Test
    void shouldValidateTokenIgnoringExpiration() {
        // Given
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 1L);
        String token = jwtService.generateToken(userDetails);

        // When
        boolean isValid = jwtService.isTokenValidIgnoringExpiration(token, userDetails);

        // Then
        assertThat(isValid).isTrue();
    }

    @Test
    void shouldGetExpirationTime() {
        // When
        long expirationTime = jwtService.getExpirationTime();

        // Then
        assertThat(expirationTime).isEqualTo(1800000L);
    }

}
