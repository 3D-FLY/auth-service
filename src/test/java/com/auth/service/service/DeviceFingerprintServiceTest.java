package com.auth.service.service;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeviceFingerprintServiceTest {

    private DeviceFingerprintService fingerprintService;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        fingerprintService = new DeviceFingerprintService();
        request = mock(HttpServletRequest.class);
    }

    @Test
    void shouldGenerateFingerprintFromIpAndUserAgent() {
        // Given
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        String fingerprint = fingerprintService.generateFingerprint(request);

        // Then
        assertThat(fingerprint).isNotNull();
        assertThat(fingerprint).isNotEmpty();
    }

    @Test
    void shouldGenerateConsistentFingerprintForSameDevice() {
        // Given
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        String fingerprint1 = fingerprintService.generateFingerprint(request);
        String fingerprint2 = fingerprintService.generateFingerprint(request);

        // Then
        assertThat(fingerprint1).isEqualTo(fingerprint2);
    }

    @Test
    void shouldGenerateDifferentFingerprintForDifferentIp() {
        // Given
        HttpServletRequest request1 = mock(HttpServletRequest.class);
        HttpServletRequest request2 = mock(HttpServletRequest.class);

        when(request1.getRemoteAddr()).thenReturn("192.168.1.1");
        when(request1.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        when(request2.getRemoteAddr()).thenReturn("192.168.1.2");
        when(request2.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        String fingerprint1 = fingerprintService.generateFingerprint(request1);
        String fingerprint2 = fingerprintService.generateFingerprint(request2);

        // Then
        assertThat(fingerprint1).isNotEqualTo(fingerprint2);
    }

    @Test
    void shouldGenerateDifferentFingerprintForDifferentUserAgent() {
        // Given
        HttpServletRequest request1 = mock(HttpServletRequest.class);
        HttpServletRequest request2 = mock(HttpServletRequest.class);

        when(request1.getRemoteAddr()).thenReturn("192.168.1.1");
        when(request1.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        when(request2.getRemoteAddr()).thenReturn("192.168.1.1");
        when(request2.getHeader("User-Agent")).thenReturn("Chrome/91.0");

        // When
        String fingerprint1 = fingerprintService.generateFingerprint(request1);
        String fingerprint2 = fingerprintService.generateFingerprint(request2);

        // Then
        assertThat(fingerprint1).isNotEqualTo(fingerprint2);
    }

    @Test
    void shouldValidateFingerprintSuccessfully() {
        // Given
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");
        String fingerprint = fingerprintService.generateFingerprint(request);

        // When
        boolean isValid = fingerprintService.validateFingerprint(fingerprint, request);

        // Then
        assertThat(isValid).isTrue();
    }

    @Test
    void shouldRejectFingerprintFromDifferentIp() {
        // Given
        HttpServletRequest originalRequest = mock(HttpServletRequest.class);
        when(originalRequest.getRemoteAddr()).thenReturn("192.168.1.1");
        when(originalRequest.getHeader("User-Agent")).thenReturn("Mozilla/5.0");
        String fingerprint = fingerprintService.generateFingerprint(originalRequest);

        HttpServletRequest newRequest = mock(HttpServletRequest.class);
        when(newRequest.getRemoteAddr()).thenReturn("192.168.1.2");
        when(newRequest.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        boolean isValid = fingerprintService.validateFingerprint(fingerprint, newRequest);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    void shouldRejectFingerprintFromDifferentUserAgent() {
        // Given
        HttpServletRequest originalRequest = mock(HttpServletRequest.class);
        when(originalRequest.getRemoteAddr()).thenReturn("192.168.1.1");
        when(originalRequest.getHeader("User-Agent")).thenReturn("Mozilla/5.0");
        String fingerprint = fingerprintService.generateFingerprint(originalRequest);

        HttpServletRequest newRequest = mock(HttpServletRequest.class);
        when(newRequest.getRemoteAddr()).thenReturn("192.168.1.1");
        when(newRequest.getHeader("User-Agent")).thenReturn("Chrome/91.0");

        // When
        boolean isValid = fingerprintService.validateFingerprint(fingerprint, newRequest);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    void shouldRejectNullFingerprint() {
        // When
        boolean isValid = fingerprintService.validateFingerprint(null, request);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    void shouldRejectEmptyFingerprint() {
        // When
        boolean isValid = fingerprintService.validateFingerprint("", request);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    void shouldExtractIpFromXForwardedForHeader() {
        // Given
        when(request.getHeader("X-Forwarded-For")).thenReturn("203.0.113.1");
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        String fingerprint = fingerprintService.generateFingerprint(request);

        // Then
        assertThat(fingerprint).isNotNull();
        assertThat(fingerprint).isNotEmpty();
    }

    @Test
    void shouldExtractFirstIpFromMultipleXForwardedForIps() {
        // Given
        when(request.getHeader("X-Forwarded-For")).thenReturn("203.0.113.1, 198.51.100.1, 192.0.2.1");
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");
        String fingerprint1 = fingerprintService.generateFingerprint(request);

        HttpServletRequest request2 = mock(HttpServletRequest.class);
        when(request2.getHeader("X-Forwarded-For")).thenReturn("203.0.113.1");
        when(request2.getHeader("User-Agent")).thenReturn("Mozilla/5.0");
        String fingerprint2 = fingerprintService.generateFingerprint(request2);

        // When - Should use first IP from X-Forwarded-For
        // Then
        assertThat(fingerprint1).isEqualTo(fingerprint2);
    }

    @Test
    void shouldHandleProxyClientIpHeader() {
        // Given
        when(request.getHeader("Proxy-Client-IP")).thenReturn("203.0.113.1");
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        String fingerprint = fingerprintService.generateFingerprint(request);

        // Then
        assertThat(fingerprint).isNotNull();
    }

    @Test
    void shouldHandleUnknownIpAddress() {
        // Given
        when(request.getHeader("X-Forwarded-For")).thenReturn("unknown");
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        String fingerprint = fingerprintService.generateFingerprint(request);

        // Then
        assertThat(fingerprint).isNotNull();
    }

    @Test
    void shouldHandleMissingUserAgent() {
        // Given
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");
        when(request.getHeader("User-Agent")).thenReturn(null);

        // When
        String fingerprint = fingerprintService.generateFingerprint(request);

        // Then
        assertThat(fingerprint).isNotNull();
        assertThat(fingerprint).isNotEmpty();
    }

    @Test
    void shouldHandleMissingIpAddress() {
        // Given
        when(request.getRemoteAddr()).thenReturn(null);
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        String fingerprint = fingerprintService.generateFingerprint(request);

        // Then
        assertThat(fingerprint).isNotNull();
        assertThat(fingerprint).isNotEmpty();
    }

    @Test
    void shouldGenerateFingerprintWithBothUnknownValues() {
        // Given
        when(request.getRemoteAddr()).thenReturn(null);
        when(request.getHeader("User-Agent")).thenReturn(null);

        // When
        String fingerprint = fingerprintService.generateFingerprint(request);

        // Then
        assertThat(fingerprint).isNotNull();
        assertThat(fingerprint).isNotEmpty();
    }

    @Test
    void shouldHashFingerprintForSecurity() {
        // Given
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        String fingerprint = fingerprintService.generateFingerprint(request);

        // Then - Fingerprint should be a base64-encoded hash, not plain text
        assertThat(fingerprint).doesNotContain("192.168.1.1");
        assertThat(fingerprint).doesNotContain("Mozilla");
        assertThat(fingerprint).matches("^[A-Za-z0-9+/]+=*$"); // Base64 pattern
    }

    @Test
    void shouldPrioritizeXForwardedForOverRemoteAddr() {
        // Given
        HttpServletRequest request1 = mock(HttpServletRequest.class);
        when(request1.getHeader("X-Forwarded-For")).thenReturn("203.0.113.1");
        when(request1.getRemoteAddr()).thenReturn("192.168.1.1");
        when(request1.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        HttpServletRequest request2 = mock(HttpServletRequest.class);
        when(request2.getHeader("X-Forwarded-For")).thenReturn("203.0.113.1");
        when(request2.getRemoteAddr()).thenReturn("192.168.1.2");
        when(request2.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        String fingerprint1 = fingerprintService.generateFingerprint(request1);
        String fingerprint2 = fingerprintService.generateFingerprint(request2);

        // Then - Should be same because X-Forwarded-For is the same
        assertThat(fingerprint1).isEqualTo(fingerprint2);
    }

    @Test
    void shouldHandleEmptyXForwardedForHeader() {
        // Given
        when(request.getHeader("X-Forwarded-For")).thenReturn("");
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        String fingerprint = fingerprintService.generateFingerprint(request);

        // Then
        assertThat(fingerprint).isNotNull();
    }

    @Test
    void shouldValidateFingerprintWithProxyHeaders() {
        // Given
        when(request.getHeader("X-Forwarded-For")).thenReturn("203.0.113.1");
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");
        String fingerprint = fingerprintService.generateFingerprint(request);

        // When
        boolean isValid = fingerprintService.validateFingerprint(fingerprint, request);

        // Then
        assertThat(isValid).isTrue();
    }

    @Test
    void shouldHandleMultipleProxyHeaders() {
        // Given
        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getHeader("Proxy-Client-IP")).thenReturn(null);
        when(request.getHeader("WL-Proxy-Client-IP")).thenReturn("203.0.113.1");
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        String fingerprint = fingerprintService.generateFingerprint(request);

        // Then
        assertThat(fingerprint).isNotNull();
    }

    @Test
    void shouldGenerateDifferentFingerprintForCompletelyDifferentDevices() {
        // Given
        HttpServletRequest mobileRequest = mock(HttpServletRequest.class);
        when(mobileRequest.getRemoteAddr()).thenReturn("192.168.1.100");
        when(mobileRequest.getHeader("User-Agent")).thenReturn("Mobile Safari/604.1");

        HttpServletRequest desktopRequest = mock(HttpServletRequest.class);
        when(desktopRequest.getRemoteAddr()).thenReturn("192.168.1.200");
        when(desktopRequest.getHeader("User-Agent")).thenReturn("Mozilla/5.0 (Windows NT 10.0)");

        // When
        String mobileFingerprint = fingerprintService.generateFingerprint(mobileRequest);
        String desktopFingerprint = fingerprintService.generateFingerprint(desktopRequest);

        // Then
        assertThat(mobileFingerprint).isNotEqualTo(desktopFingerprint);
    }

    @Test
    void shouldGenerateBase64EncodedFingerprint() {
        // Given
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");
        when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");

        // When
        String fingerprint = fingerprintService.generateFingerprint(request);

        // Then
        assertThat(fingerprint).isBase64();
    }
}
