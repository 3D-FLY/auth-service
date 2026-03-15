package com.auth.service.service;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TokenBlacklistServiceTest {

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private TokenBlacklistService tokenBlacklistService;

    private String validToken;
    private String anotherValidToken;

    @BeforeEach
    void setUp() {
        validToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ0ZXN0QGV4YW1wbGUuY29tIiwiZXhwIjoxNzA1MjM0NTY3fQ.signature123";
        anotherValidToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ0ZXN0QGV4YW1wbGUuY29tIiwiZXhwIjoxNzA1MjM0NTY3fQ.signature456";
    }

    @Test
    void shouldBlacklistToken() {
        // Given
        Date expiration = new Date(System.currentTimeMillis() + 3600000);
        when(jwtService.extractClaim(eq(validToken), any(Function.class))).thenReturn(expiration);

        // When
        tokenBlacklistService.blacklistToken(validToken);

        // Then
        assertThat(tokenBlacklistService.isBlacklisted(validToken)).isTrue();
        assertThat(tokenBlacklistService.getBlacklistSize()).isEqualTo(1);
    }

    @Test
    void shouldNotBlacklistTokenWhenExceptionOccurs() {
        // Given
        when(jwtService.extractClaim(eq(validToken), any(Function.class)))
                .thenThrow(new RuntimeException("Invalid token"));

        // When
        tokenBlacklistService.blacklistToken(validToken);

        // Then
        assertThat(tokenBlacklistService.isBlacklisted(validToken)).isFalse();
        assertThat(tokenBlacklistService.getBlacklistSize()).isEqualTo(0);
    }

    @Test
    void shouldReturnFalseForNonBlacklistedToken() {
        // When
        boolean isBlacklisted = tokenBlacklistService.isBlacklisted(validToken);

        // Then
        assertThat(isBlacklisted).isFalse();
    }

    @Test
    void shouldReturnTrueForBlacklistedToken() {
        // Given
        Date expiration = new Date(System.currentTimeMillis() + 3600000);
        when(jwtService.extractClaim(eq(validToken), any(Function.class))).thenReturn(expiration);
        tokenBlacklistService.blacklistToken(validToken);

        // When
        boolean isBlacklisted = tokenBlacklistService.isBlacklisted(validToken);

        // Then
        assertThat(isBlacklisted).isTrue();
    }

    @Test
    void shouldBlacklistMultipleTokens() {
        // Given
        Date expiration = new Date(System.currentTimeMillis() + 3600000);
        when(jwtService.extractClaim(anyString(), any(Function.class))).thenReturn(expiration);

        // When
        tokenBlacklistService.blacklistToken(validToken);
        tokenBlacklistService.blacklistToken(anotherValidToken);

        // Then
        assertThat(tokenBlacklistService.isBlacklisted(validToken)).isTrue();
        assertThat(tokenBlacklistService.isBlacklisted(anotherValidToken)).isTrue();
        assertThat(tokenBlacklistService.getBlacklistSize()).isEqualTo(2);
    }

    @Test
    void shouldNotBlacklistSameTokenTwice() {
        // Given
        Date expiration = new Date(System.currentTimeMillis() + 3600000);
        when(jwtService.extractClaim(eq(validToken), any(Function.class))).thenReturn(expiration);

        // When
        tokenBlacklistService.blacklistToken(validToken);
        tokenBlacklistService.blacklistToken(validToken);

        // Then
        assertThat(tokenBlacklistService.getBlacklistSize()).isEqualTo(1);
    }

    @Test
    void shouldCleanupExpiredTokens() throws InterruptedException {
        // Given
        Date expiredDate = new Date(System.currentTimeMillis() - 1000); // Already expired
        Date validDate = new Date(System.currentTimeMillis() + 3600000); // Valid for 1 hour

        when(jwtService.extractClaim(eq(validToken), any(Function.class))).thenReturn(expiredDate);
        when(jwtService.extractClaim(eq(anotherValidToken), any(Function.class))).thenReturn(validDate);

        tokenBlacklistService.blacklistToken(validToken);
        tokenBlacklistService.blacklistToken(anotherValidToken);

        assertThat(tokenBlacklistService.getBlacklistSize()).isEqualTo(2);

        // Wait a bit to ensure expired tokens are in the past
        Thread.sleep(10);

        // When
        tokenBlacklistService.cleanupExpiredTokens();

        // Then
        assertThat(tokenBlacklistService.getBlacklistSize()).isEqualTo(1);
        assertThat(tokenBlacklistService.isBlacklisted(validToken)).isFalse();
        assertThat(tokenBlacklistService.isBlacklisted(anotherValidToken)).isTrue();
    }

    @Test
    void shouldNotRemoveNonExpiredTokensDuringCleanup() {
        // Given
        Date validDate = new Date(System.currentTimeMillis() + 3600000);
        when(jwtService.extractClaim(eq(validToken), any(Function.class))).thenReturn(validDate);

        tokenBlacklistService.blacklistToken(validToken);

        // When
        tokenBlacklistService.cleanupExpiredTokens();

        // Then
        assertThat(tokenBlacklistService.getBlacklistSize()).isEqualTo(1);
        assertThat(tokenBlacklistService.isBlacklisted(validToken)).isTrue();
    }

    @Test
    void shouldHandleEmptyBlacklistDuringCleanup() {
        // When
        tokenBlacklistService.cleanupExpiredTokens();

        // Then
        assertThat(tokenBlacklistService.getBlacklistSize()).isEqualTo(0);
    }

    @Test
    void shouldGetBlacklistSize() {
        // Given
        Date expiration = new Date(System.currentTimeMillis() + 3600000);
        when(jwtService.extractClaim(anyString(), any(Function.class))).thenReturn(expiration);

        // When
        int initialSize = tokenBlacklistService.getBlacklistSize();
        tokenBlacklistService.blacklistToken(validToken);
        int afterFirstToken = tokenBlacklistService.getBlacklistSize();
        tokenBlacklistService.blacklistToken(anotherValidToken);
        int afterSecondToken = tokenBlacklistService.getBlacklistSize();

        // Then
        assertThat(initialSize).isEqualTo(0);
        assertThat(afterFirstToken).isEqualTo(1);
        assertThat(afterSecondToken).isEqualTo(2);
    }

    @Test
    void shouldHandleTokenWithoutProperFormat() {
        // Given
        String malformedToken = "not.a.proper.jwt.token.format";
        Date expiration = new Date(System.currentTimeMillis() + 3600000);
        when(jwtService.extractClaim(eq(malformedToken), any(Function.class))).thenReturn(expiration);

        // When
        tokenBlacklistService.blacklistToken(malformedToken);

        // Then
        assertThat(tokenBlacklistService.isBlacklisted(malformedToken)).isTrue();
    }

    @Test
    void shouldUseTokenSignatureAsHash() {
        // Given
        String tokenWithSignature = "header.payload.uniqueSignature123";
        Date expiration = new Date(System.currentTimeMillis() + 3600000);
        when(jwtService.extractClaim(eq(tokenWithSignature), any(Function.class))).thenReturn(expiration);

        // When
        tokenBlacklistService.blacklistToken(tokenWithSignature);

        // Then
        assertThat(tokenBlacklistService.isBlacklisted(tokenWithSignature)).isTrue();
    }

    @Test
    void shouldHandleTokensWithSamePayloadButDifferentSignature() {
        // Given
        String token1 = "header.payload.signature1";
        String token2 = "header.payload.signature2";
        Date expiration = new Date(System.currentTimeMillis() + 3600000);
        when(jwtService.extractClaim(anyString(), any(Function.class))).thenReturn(expiration);

        // When
        tokenBlacklistService.blacklistToken(token1);

        // Then
        assertThat(tokenBlacklistService.isBlacklisted(token1)).isTrue();
        assertThat(tokenBlacklistService.isBlacklisted(token2)).isFalse();
    }

    @Test
    void shouldCleanupOnlyFullyExpiredTokens() throws InterruptedException {
        // Given
        Date justExpired = new Date(System.currentTimeMillis() - 100);
        Date notYetExpired = new Date(System.currentTimeMillis() + 100);

        when(jwtService.extractClaim(eq(validToken), any(Function.class))).thenReturn(justExpired);
        when(jwtService.extractClaim(eq(anotherValidToken), any(Function.class))).thenReturn(notYetExpired);

        tokenBlacklistService.blacklistToken(validToken);
        tokenBlacklistService.blacklistToken(anotherValidToken);

        Thread.sleep(10);

        // When
        tokenBlacklistService.cleanupExpiredTokens();

        // Then
        assertThat(tokenBlacklistService.isBlacklisted(validToken)).isFalse();
        assertThat(tokenBlacklistService.isBlacklisted(anotherValidToken)).isTrue();
    }
}
