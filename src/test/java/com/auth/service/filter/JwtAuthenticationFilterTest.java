package com.auth.service.filter;

import com.auth.service.entity.User;
import com.auth.service.service.CookieService;
import com.auth.service.service.DeviceFingerprintService;
import com.auth.service.service.JwtService;
import com.auth.service.service.TokenBlacklistService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UserDetailsService userDetailsService;

    @Mock
    private DeviceFingerprintService fingerprintService;

    @Mock
    private TokenBlacklistService blacklistService;

    @Mock
    private CookieService cookieService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private User testUser;

    @BeforeEach
    void setUp() {
        // Clear security context before each test
        SecurityContextHolder.clearContext();

        // Set default configuration
        ReflectionTestUtils.setField(jwtAuthenticationFilter, "headerFallbackEnabled", true);

        testUser = User.builder()
                .id(1L)
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .password("encodedPassword")
                .role(User.Role.SELLER)
                .enabled(true)
                .emailVerified(true)
                .accountNonExpired(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void shouldAuthenticateUserWithValidCookieToken() throws ServletException, IOException {
        // Given
        String token = "valid-jwt-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(jwtService.isTokenValid(token, testUser)).thenReturn(true);
        when(jwtService.extractFingerprint(token)).thenReturn("fingerprint");
        when(fingerprintService.validateFingerprint("fingerprint", request)).thenReturn(true);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isEqualTo(testUser);
        assertThat(SecurityContextHolder.getContext().getAuthentication().isAuthenticated()).isTrue();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldAuthenticateUserWithAuthorizationHeaderWhenFallbackEnabled() throws ServletException, IOException {
        // Given
        String token = "valid-jwt-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(null);
        when(request.getHeader("Authorization")).thenReturn("Bearer " + token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(jwtService.isTokenValid(token, testUser)).thenReturn(true);
        when(jwtService.extractFingerprint(token)).thenReturn("fingerprint");
        when(fingerprintService.validateFingerprint("fingerprint", request)).thenReturn(true);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldNotAuthenticateWhenHeaderFallbackDisabled() throws ServletException, IOException {
        // Given
        ReflectionTestUtils.setField(jwtAuthenticationFilter, "headerFallbackEnabled", false);
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(null);
        // Note: Authorization header is not mocked because it should never be accessed when fallback is disabled

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
        verify(jwtService, never()).extractUsername(anyString());
    }

    @Test
    void shouldContinueFilterChainWhenNoTokenProvided() throws ServletException, IOException {
        // Given
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(null);
        when(request.getHeader("Authorization")).thenReturn(null);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
        verify(jwtService, never()).extractUsername(anyString());
    }

    @Test
    void shouldRejectBlacklistedToken() throws ServletException, IOException {
        // Given
        String token = "blacklisted-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(true);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
        verify(jwtService, never()).extractUsername(anyString());
    }

    @Test
    void shouldRejectInvalidToken() throws ServletException, IOException {
        // Given
        String token = "invalid-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(jwtService.isTokenValid(token, testUser)).thenReturn(false);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldRejectTokenWithInvalidFingerprint() throws ServletException, IOException {
        // Given
        String token = "valid-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(jwtService.isTokenValid(token, testUser)).thenReturn(true);
        when(jwtService.extractFingerprint(token)).thenReturn("fingerprint");
        when(fingerprintService.validateFingerprint("fingerprint", request)).thenReturn(false);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldRejectTokenWithNullFingerprint() throws ServletException, IOException {
        // Given
        String token = "token-without-fingerprint";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(jwtService.isTokenValid(token, testUser)).thenReturn(true);
        when(jwtService.extractFingerprint(token)).thenReturn(null);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
        verify(fingerprintService, never()).validateFingerprint(anyString(), any());
    }

    @Test
    void shouldHandleExceptionDuringTokenExtraction() throws ServletException, IOException {
        // Given
        String token = "problematic-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenThrow(new RuntimeException("Token parsing error"));

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldHandleUserNotFoundException() throws ServletException, IOException {
        // Given
        String token = "valid-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn("nonexistent@example.com");
        when(userDetailsService.loadUserByUsername("nonexistent@example.com"))
                .thenThrow(new RuntimeException("User not found"));

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldNotAuthenticateWhenUserAlreadyAuthenticated() throws ServletException, IOException {
        // Given
        String token = "valid-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn("test@example.com");

        // Set existing authentication
        org.springframework.security.authentication.UsernamePasswordAuthenticationToken existingAuth =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        testUser, null, testUser.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(existingAuth);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isEqualTo(existingAuth);
        verify(userDetailsService, never()).loadUserByUsername(anyString());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldHandleAuthorizationHeaderWithoutBearerPrefix() throws ServletException, IOException {
        // Given
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(null);
        when(request.getHeader("Authorization")).thenReturn("InvalidPrefix token");

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
        verify(jwtService, never()).extractUsername(anyString());
    }

    @Test
    void shouldHandleEmptyAuthorizationHeader() throws ServletException, IOException {
        // Given
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(null);
        when(request.getHeader("Authorization")).thenReturn("");

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldExtractUsernameFromTokenCorrectly() throws ServletException, IOException {
        // Given
        String token = "valid-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(jwtService.isTokenValid(token, testUser)).thenReturn(true);
        when(jwtService.extractFingerprint(token)).thenReturn("fingerprint");
        when(fingerprintService.validateFingerprint("fingerprint", request)).thenReturn(true);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(jwtService).extractUsername(token);
        verify(userDetailsService).loadUserByUsername("test@example.com");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
    }

    @Test
    void shouldSetAuthenticationDetailsFromRequest() throws ServletException, IOException {
        // Given
        String token = "valid-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(jwtService.isTokenValid(token, testUser)).thenReturn(true);
        when(jwtService.extractFingerprint(token)).thenReturn("fingerprint");
        when(fingerprintService.validateFingerprint("fingerprint", request)).thenReturn(true);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getDetails()).isNotNull();
    }

    @Test
    void shouldClearSecurityContextOnFingerprintMismatch() throws ServletException, IOException {
        // Given
        String token = "valid-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(jwtService.isTokenValid(token, testUser)).thenReturn(true);
        when(jwtService.extractFingerprint(token)).thenReturn("fingerprint");
        when(fingerprintService.validateFingerprint("fingerprint", request)).thenReturn(false);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void shouldClearSecurityContextOnException() throws ServletException, IOException {
        // Given
        String token = "problematic-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenThrow(new RuntimeException("Database error"));

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldClearSecurityContextWhenTokenBlacklisted() throws ServletException, IOException {
        // Given
        String token = "blacklisted-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(true);

        // Set existing authentication that should be cleared
        org.springframework.security.authentication.UsernamePasswordAuthenticationToken existingAuth =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        testUser, null, testUser.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(existingAuth);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldPreferCookieOverAuthorizationHeader() throws ServletException, IOException {
        // Given
        String cookieToken = "cookie-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(cookieToken);
        // Note: Authorization header is not mocked because cookie is present and has priority
        when(blacklistService.isBlacklisted(cookieToken)).thenReturn(false);
        when(jwtService.extractUsername(cookieToken)).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(jwtService.isTokenValid(cookieToken, testUser)).thenReturn(true);
        when(jwtService.extractFingerprint(cookieToken)).thenReturn("fingerprint");
        when(fingerprintService.validateFingerprint("fingerprint", request)).thenReturn(true);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        verify(jwtService).extractUsername(cookieToken);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
    }

    @Test
    void shouldGrantCorrectAuthorities() throws ServletException, IOException {
        // Given
        String token = "valid-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(jwtService.isTokenValid(token, testUser)).thenReturn(true);
        when(jwtService.extractFingerprint(token)).thenReturn("fingerprint");
        when(fingerprintService.validateFingerprint("fingerprint", request)).thenReturn(true);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
                .hasSize(1);
        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities().iterator().next().getAuthority())
                .isEqualTo("ROLE_SELLER");
    }

    @Test
    void shouldHandleNullUsernameFromToken() throws ServletException, IOException {
        // Given
        String token = "token-without-username";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn(null);

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(userDetailsService, never()).loadUserByUsername(anyString());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldHandleEmptyUsernameFromToken() throws ServletException, IOException {
        // Given
        String token = "token-with-empty-username";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(request, "access_token")).thenReturn(token);
        when(blacklistService.isBlacklisted(token)).thenReturn(false);
        when(jwtService.extractUsername(token)).thenReturn("");

        // When
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(filterChain).doFilter(request, response);
    }
}
