package com.auth.service.service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Arrays;

@Service
@Slf4j
public class CookieService {

    @Value("${app.cookie.access-token-name}")
    private String accessTokenName;

    @Value("${app.cookie.refresh-token-name}")
    private String refreshTokenName;

    @Value("${app.cookie.secure}")
    private boolean secure;

    @Value("${app.cookie.same-site}")
    private String sameSite;

    @Value("${app.jwt.expiration}")
    private long accessTokenExpiration;

    @Value("${app.jwt.refresh-expiration}")
    private long refreshTokenExpiration;

    /**
     * Creates an access token cookie with 30-minute expiration.
     */
    public ResponseCookie createAccessTokenCookie(String token) {
        return createCookie(accessTokenName, token, accessTokenExpiration / 1000);
    }

    /**
     * Creates a refresh token cookie with 7-day expiration.
     */
    public ResponseCookie createRefreshTokenCookie(String token) {
        return createCookie(refreshTokenName, token, refreshTokenExpiration / 1000);
    }

    /**
     * Creates a cookie with maxAge=0 to delete it from browser.
     */
    public ResponseCookie createDeleteCookie(String cookieName) {
        return createCookie(cookieName, "", 0);
    }

    /**
     * Creates a ResponseCookie with security attributes.
     */
    private ResponseCookie createCookie(String name, String value, long maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)       // Prevents JavaScript access (XSS protection)
                .secure(secure)       // HTTPS only in production
                .path("/")            // Available site-wide
                .maxAge(maxAge)       // Expiration time
                .sameSite(sameSite)   // CSRF protection
                .build();
    }

    /**
     * Extracts token value from cookie.
     * Returns null if cookie not found.
     */
    public String extractTokenFromCookie(HttpServletRequest request, String cookieName) {
        if (request.getCookies() == null) {
            return null;
        }

        return Arrays.stream(request.getCookies())
                .filter(cookie -> cookieName.equals(cookie.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }

    public String getAccessTokenName() {
        return accessTokenName;
    }

    public String getRefreshTokenName() {
        return refreshTokenName;
    }
}