package com.auth.service.filter;

import com.auth.service.service.CookieService;
import com.auth.service.service.DeviceFingerprintService;
import com.auth.service.service.JwtService;
import com.auth.service.service.TokenBlacklistService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final DeviceFingerprintService fingerprintService;
    private final TokenBlacklistService blacklistService;
    private final CookieService cookieService;

    @Value("${app.auth.header-fallback-enabled}")
    private boolean headerFallbackEnabled;
    
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String jwt = null;
        String authMethod = null;
        String userEmail;

        // STRATEGY 1: Try to extract from cookie (preferred)
        jwt = cookieService.extractTokenFromCookie(request, cookieService.getAccessTokenName());
        if (jwt != null) {
            authMethod = "cookie";
            log.debug("Token extracted from cookie");
        }

        // STRATEGY 2: Fallback to Authorization header (backward compatibility)
        if (jwt == null && headerFallbackEnabled) {
            final String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                jwt = authHeader.substring(7);
                authMethod = "header";
                log.warn("Token extracted from Authorization header - DEPRECATED. Please migrate to cookie-based auth.");
            }
        }

        // No token found - allow request to proceed (may hit public endpoint)
        if (jwt == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // Check if token is blacklisted (logged out)
            if (blacklistService.isBlacklisted(jwt)) {
                log.warn("Token is blacklisted (user logged out)");
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            userEmail = jwtService.extractUsername(jwt);

            // If we have a username and user is not authenticated yet
            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = this.userDetailsService.loadUserByUsername(userEmail);

                // Validate token signature and expiration
                if (jwtService.isTokenValid(jwt, userDetails)) {
                    // Validate device fingerprint to prevent token theft
                    String tokenFingerprint = jwtService.extractFingerprint(jwt);

                    if (tokenFingerprint != null && fingerprintService.validateFingerprint(tokenFingerprint, request)) {
                        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities()
                        );
                        authToken.setDetails(
                                new WebAuthenticationDetailsSource().buildDetails(request)
                        );
                        SecurityContextHolder.getContext().setAuthentication(authToken);

                        log.debug("Successfully authenticated user: {} via {}", userEmail, authMethod);
                    } else {
                        log.warn("Device fingerprint validation failed for user: {} - possible token theft", userEmail);
                        SecurityContextHolder.clearContext();
                    }
                } else {
                    log.warn("Invalid JWT token for user: {}", userEmail);
                }
            }
        } catch (Exception e) {
            log.error("Cannot set user authentication: {}", e.getMessage());
            // Clear context if there's an error
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
