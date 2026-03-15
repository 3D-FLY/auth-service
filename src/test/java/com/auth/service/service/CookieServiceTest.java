package com.auth.service.service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CookieServiceTest {

    private CookieService cookieService;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        cookieService = new CookieService();
        request = mock(HttpServletRequest.class);

        // Set up configuration values
        ReflectionTestUtils.setField(cookieService, "accessTokenName", "access_token");
        ReflectionTestUtils.setField(cookieService, "refreshTokenName", "refresh_token");
        ReflectionTestUtils.setField(cookieService, "secure", true);
        ReflectionTestUtils.setField(cookieService, "sameSite", "Strict");
        ReflectionTestUtils.setField(cookieService, "accessTokenExpiration", 1800000L); // 30 minutes
        ReflectionTestUtils.setField(cookieService, "refreshTokenExpiration", 604800000L); // 7 days
    }

    @Test
    void shouldCreateAccessTokenCookie() {
        // When
        ResponseCookie cookie = cookieService.createAccessTokenCookie("test-access-token");

        // Then
        assertThat(cookie.getName()).isEqualTo("access_token");
        assertThat(cookie.getValue()).isEqualTo("test-access-token");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isTrue();
        assertThat(cookie.getPath()).isEqualTo("/");
        assertThat(cookie.getSameSite()).isEqualTo("Strict");
        assertThat(cookie.getMaxAge().getSeconds()).isEqualTo(1800); // 30 minutes in seconds
    }

    @Test
    void shouldCreateRefreshTokenCookie() {
        // When
        ResponseCookie cookie = cookieService.createRefreshTokenCookie("test-refresh-token");

        // Then
        assertThat(cookie.getName()).isEqualTo("refresh_token");
        assertThat(cookie.getValue()).isEqualTo("test-refresh-token");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isTrue();
        assertThat(cookie.getPath()).isEqualTo("/");
        assertThat(cookie.getSameSite()).isEqualTo("Strict");
        assertThat(cookie.getMaxAge().getSeconds()).isEqualTo(604800); // 7 days in seconds
    }

    @Test
    void shouldCreateDeleteCookie() {
        // When
        ResponseCookie cookie = cookieService.createDeleteCookie("access_token");

        // Then
        assertThat(cookie.getName()).isEqualTo("access_token");
        assertThat(cookie.getValue()).isEmpty();
        assertThat(cookie.getMaxAge().getSeconds()).isEqualTo(0);
        assertThat(cookie.isHttpOnly()).isTrue();
    }

    @Test
    void shouldExtractTokenFromCookie() {
        // Given
        Cookie[] cookies = {
            new Cookie("access_token", "test-token-value"),
            new Cookie("other_cookie", "other-value")
        };
        when(request.getCookies()).thenReturn(cookies);

        // When
        String token = cookieService.extractTokenFromCookie(request, "access_token");

        // Then
        assertThat(token).isEqualTo("test-token-value");
    }

    @Test
    void shouldReturnNullWhenCookieNotFound() {
        // Given
        Cookie[] cookies = {
            new Cookie("other_cookie", "other-value")
        };
        when(request.getCookies()).thenReturn(cookies);

        // When
        String token = cookieService.extractTokenFromCookie(request, "access_token");

        // Then
        assertThat(token).isNull();
    }

    @Test
    void shouldReturnNullWhenNoCookiesPresent() {
        // Given
        when(request.getCookies()).thenReturn(null);

        // When
        String token = cookieService.extractTokenFromCookie(request, "access_token");

        // Then
        assertThat(token).isNull();
    }

    @Test
    void shouldReturnNullWhenCookiesArrayIsEmpty() {
        // Given
        when(request.getCookies()).thenReturn(new Cookie[0]);

        // When
        String token = cookieService.extractTokenFromCookie(request, "access_token");

        // Then
        assertThat(token).isNull();
    }

    @Test
    void shouldExtractRefreshTokenFromCookie() {
        // Given
        Cookie[] cookies = {
            new Cookie("access_token", "access-value"),
            new Cookie("refresh_token", "refresh-value")
        };
        when(request.getCookies()).thenReturn(cookies);

        // When
        String token = cookieService.extractTokenFromCookie(request, "refresh_token");

        // Then
        assertThat(token).isEqualTo("refresh-value");
    }

    @Test
    void shouldGetAccessTokenName() {
        // When
        String name = cookieService.getAccessTokenName();

        // Then
        assertThat(name).isEqualTo("access_token");
    }

    @Test
    void shouldGetRefreshTokenName() {
        // When
        String name = cookieService.getRefreshTokenName();

        // Then
        assertThat(name).isEqualTo("refresh_token");
    }

    @Test
    void shouldCreateCookieWithHttpOnlyFlagForSecurity() {
        // When
        ResponseCookie cookie = cookieService.createAccessTokenCookie("token");

        // Then
        assertThat(cookie.isHttpOnly()).isTrue();
    }

    @Test
    void shouldCreateCookieWithSecureFlagInProduction() {
        // When
        ResponseCookie cookie = cookieService.createAccessTokenCookie("token");

        // Then
        assertThat(cookie.isSecure()).isTrue();
    }

    @Test
    void shouldCreateCookieWithoutSecureFlagInDevelopment() {
        // Given
        ReflectionTestUtils.setField(cookieService, "secure", false);

        // When
        ResponseCookie cookie = cookieService.createAccessTokenCookie("token");

        // Then
        assertThat(cookie.isSecure()).isFalse();
    }

    @Test
    void shouldCreateCookieWithSameSiteAttribute() {
        // When
        ResponseCookie cookie = cookieService.createAccessTokenCookie("token");

        // Then
        assertThat(cookie.getSameSite()).isEqualTo("Strict");
    }

    @Test
    void shouldCreateCookieWithLaxSameSite() {
        // Given
        ReflectionTestUtils.setField(cookieService, "sameSite", "Lax");

        // When
        ResponseCookie cookie = cookieService.createAccessTokenCookie("token");

        // Then
        assertThat(cookie.getSameSite()).isEqualTo("Lax");
    }

    @Test
    void shouldCreateCookieWithRootPath() {
        // When
        ResponseCookie cookie = cookieService.createAccessTokenCookie("token");

        // Then
        assertThat(cookie.getPath()).isEqualTo("/");
    }

    @Test
    void shouldHandleMultipleCookiesWithSameName() {
        // Given - In real scenario, this shouldn't happen, but let's test it
        Cookie[] cookies = {
            new Cookie("access_token", "first-value"),
            new Cookie("access_token", "second-value")
        };
        when(request.getCookies()).thenReturn(cookies);

        // When
        String token = cookieService.extractTokenFromCookie(request, "access_token");

        // Then
        assertThat(token).isEqualTo("first-value"); // Should return the first match
    }

    @Test
    void shouldCreateCookieWithCorrectMaxAge() {
        // Given
        ReflectionTestUtils.setField(cookieService, "accessTokenExpiration", 3600000L); // 1 hour

        // When
        ResponseCookie cookie = cookieService.createAccessTokenCookie("token");

        // Then
        assertThat(cookie.getMaxAge().getSeconds()).isEqualTo(3600);
    }

    @Test
    void shouldExtractTokenWithSpecialCharacters() {
        // Given
        String specialToken = "token-with-special_chars.123";
        Cookie[] cookies = {
            new Cookie("access_token", specialToken)
        };
        when(request.getCookies()).thenReturn(cookies);

        // When
        String token = cookieService.extractTokenFromCookie(request, "access_token");

        // Then
        assertThat(token).isEqualTo(specialToken);
    }

    @Test
    void shouldExtractTokenWithLongValue() {
        // Given
        String longToken = "a".repeat(500);
        Cookie[] cookies = {
            new Cookie("access_token", longToken)
        };
        when(request.getCookies()).thenReturn(cookies);

        // When
        String token = cookieService.extractTokenFromCookie(request, "access_token");

        // Then
        assertThat(token).isEqualTo(longToken);
    }
}
