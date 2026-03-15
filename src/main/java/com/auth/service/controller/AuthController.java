package com.auth.service.controller;

import com.auth.service.dto.*;
import com.auth.service.entity.User;
import com.auth.service.enums.AuthenticationType;
import com.auth.service.exception.InvalidCredentialsException;
import com.auth.service.factory.AuthenticationStrategyFactory;
import com.auth.service.service.CookieService;
import com.auth.service.service.DeviceFingerprintService;
import com.auth.service.service.JwtService;
import com.auth.service.service.MultiAuthService;
import com.auth.service.service.PasswordResetService;
import com.auth.service.service.TokenBlacklistService;
import com.auth.service.strategy.AuthenticationResult;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final MultiAuthService authService;
    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final DeviceFingerprintService fingerprintService;
    private final TokenBlacklistService blacklistService;
    private final CookieService cookieService;
    private final PasswordResetService passwordResetService;

    @Value("${app.auth.include-token-in-response}")
    private boolean includeTokenInResponse;
    
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        log.info("Registration request received for email: {} with auth type: {}", 
                request.getEmail(), request.getAuthenticationType());
        
        AuthenticationResult result = authService.register(request);
        
        if (result.isSuccess()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(result.getAuthResponse());
        } else {
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", result.getMessage()));
        }
    }
    
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        log.info("Login request received for email: {} with auth type: {}",
                request.getEmail(), request.getAuthenticationType());
        AuthResponse response = authService.login(request);

        // Replace token with fingerprinted version for security
        response = addFingerprintToToken(response, httpRequest);

        // Set cookies in response
        setCookiesInResponse(response, httpRequest, httpResponse);

        // Optionally remove token from body (for cookie-only mode)
        if (!includeTokenInResponse) {
            response.setToken(null);
        }

        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/google")
    public ResponseEntity<AuthResponse> googleAuth(
            @Valid @RequestBody GoogleAuthRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        log.info("Google authentication request received");
        AuthResponse response = authService.loginWithGoogle(request);

        // Replace token with fingerprinted version for security
        response = addFingerprintToToken(response, httpRequest);

        // Set cookies in response
        setCookiesInResponse(response, httpRequest, httpResponse);

        // Optionally remove token from body
        if (!includeTokenInResponse) {
            response.setToken(null);
        }

        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify-email")
    public ResponseEntity<AuthResponse> verifyEmail(
            @Valid @RequestBody EmailVerificationRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        log.info("Email verification request received for email: {}", request.getEmail());
        AuthResponse response = authService.verifyEmail(request);

        // Replace token with fingerprinted version for security
        response = addFingerprintToToken(response, httpRequest);

        // Set cookies in response
        setCookiesInResponse(response, httpRequest, httpResponse);

        // Optionally remove token from body
        if (!includeTokenInResponse) {
            response.setToken(null);
        }

        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/resend-verification")
    public ResponseEntity<Map<String, String>> resendVerificationCode(@Valid @RequestBody ResendVerificationRequest request) {
        log.info("Resend verification code request received for email: {}", request.getEmail());
        String message = authService.resendVerificationCode(request);
        return ResponseEntity.ok(Map.of("message", message));
    }

    @PostMapping("/forgot-password")
    public PasswordResetResponseDTO forgotPassword(@Valid @RequestBody PasswordResetRequestDTO request) {
        log.info("Password reset request received for email: {}", request.getEmail());
        String message = passwordResetService.initiatePasswordReset(request.getEmail());
        return PasswordResetResponseDTO.builder()
                .message(message)
                .build();
    }

    @PostMapping("/validate-reset-token")
    public ValidateTokenResponseDTO validateResetToken(@Valid @RequestBody ValidateResetTokenRequestDTO request) {
        log.info("Reset token validation request received");
        boolean isValid = passwordResetService.validateResetToken(request.getToken());
        return ValidateTokenResponseDTO.builder()
                .valid(isValid)
                .message("Token is valid")
                .build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordRequestDTO request) {
        log.info("Password reset confirmation request received");
        String message = passwordResetService.resetPassword(
            request.getToken(),
            request.getNewPassword(),
            request.getConfirmPassword()
        );
        return ResponseEntity.ok(Map.of("message", message));
    }

    @GetMapping("/types")
    public ResponseEntity<Map<AuthenticationType, AuthenticationStrategyFactory.AuthenticationInfo>> getAuthTypes() {
        Map<AuthenticationType, AuthenticationStrategyFactory.AuthenticationInfo> authTypes = 
                authService.getAvailableAuthTypes();
        return ResponseEntity.ok(authTypes);
    }
    
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Multi-Authentication service is running");
    }

    @GetMapping("/validate-token")
    public ResponseEntity<AuthResponse> validateToken() {
        log.info("Token validation request received");
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new InvalidCredentialsException("Invalid or expired token");
        }

        User user = (User) authentication.getPrincipal();

        AuthResponse response = AuthResponse.builder()
                .tokenType("Bearer")
                .expiresIn(jwtService.getExpirationTime() / 1000)
                .user(buildUserInfo(user))
                .build();

        log.info("Token validated successfully for user: {}", user.getEmail());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/debug/token")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> debugToken(HttpServletRequest request) {
        log.info("Token debug request received");

        String token = extractTokenFromRequest(request);
        if (token == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "No token provided"));
        }

        try {
            Map<String, Object> tokenInfo = new HashMap<>();
            tokenInfo.put("username", jwtService.extractUsername(token));
            tokenInfo.put("allClaims", jwtService.extractAllClaims(token));
            tokenInfo.put("isExpired", jwtService.isTokenExpired(token));

            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof User user) {
                tokenInfo.put("currentUser", Map.of(
                    "id", user.getId(),
                    "email", user.getEmail(),
                    "role", user.getRole().name(),
                    "authorities", user.getAuthorities().stream()
                        .map(a -> a.getAuthority())
                        .toList()
                ));
            }

            return ResponseEntity.ok(tokenInfo);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid token: " + e.getMessage()));
        }
    }

    private String extractTokenFromRequest(HttpServletRequest request) {
        // Try cookie first
        String token = cookieService.extractTokenFromCookie(request, cookieService.getAccessTokenName());

        // Fallback to Authorization header
        if (token == null) {
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7);
            }
        }

        return token;
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<AuthResponse> refreshToken(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        log.info("Token refresh request received");

        try {
            // TRY COOKIE FIRST
            String refreshToken = cookieService.extractTokenFromCookie(
                httpRequest,
                cookieService.getRefreshTokenName()
            );

            if (refreshToken == null) {
                throw new InvalidCredentialsException("No refresh token provided");
            }

            String username = jwtService.extractUsernameIgnoringExpiration(refreshToken);
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);

            if (!jwtService.isTokenValidIgnoringExpiration(refreshToken, userDetails)) {
                throw new InvalidCredentialsException("Invalid refresh token");
            }

            // Generate new tokens
            String deviceFingerprint = fingerprintService.generateFingerprint(httpRequest);
            String newAccessToken = jwtService.generateTokenWithFingerprint(userDetails, deviceFingerprint);
            String newRefreshToken = jwtService.generateRefreshToken(userDetails);

            User user = (User) userDetails;

            // Set new cookies
            httpResponse.addHeader(HttpHeaders.SET_COOKIE,
                cookieService.createAccessTokenCookie(newAccessToken).toString());
            httpResponse.addHeader(HttpHeaders.SET_COOKIE,
                cookieService.createRefreshTokenCookie(newRefreshToken).toString());

            AuthResponse response = AuthResponse.builder()
                    .token(includeTokenInResponse ? newAccessToken : null)
                    .tokenType("Bearer")
                    .expiresIn(jwtService.getExpirationTime() / 1000)
                    .user(buildUserInfo(user))
                    .build();

            log.info("Token refreshed successfully for user: {}", user.getEmail());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Token refresh failed: {}", e.getMessage());
            throw new InvalidCredentialsException("Invalid or malformed token");
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            HttpServletRequest request,
            HttpServletResponse response) {

        log.info("Logout request received");

        try {
            // TRY COOKIE FIRST
            String token = cookieService.extractTokenFromCookie(
                request,
                cookieService.getAccessTokenName()
            );

            // Fallback to header
            if (token == null) {
                String authHeader = request.getHeader("Authorization");
                if (authHeader != null && authHeader.startsWith("Bearer ")) {
                    token = authHeader.substring(7);
                }
            }

            if (token != null) {
                blacklistService.blacklistToken(token);

                // CLEAR COOKIES
                response.addHeader(HttpHeaders.SET_COOKIE,
                    cookieService.createDeleteCookie(cookieService.getAccessTokenName()).toString());
                response.addHeader(HttpHeaders.SET_COOKIE,
                    cookieService.createDeleteCookie(cookieService.getRefreshTokenName()).toString());

                log.info("User logged out successfully");
                return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
            }

            return ResponseEntity.badRequest().body(Map.of("error", "No token provided"));
        } catch (Exception e) {
            log.error("Logout failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Logout failed"));
        }
    }

    private AuthResponse addFingerprintToToken(AuthResponse response, HttpServletRequest request) {
        try {
            // Extract user email from the existing token
            String username = jwtService.extractUsername(response.getToken());
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);

            // Generate device fingerprint and create new token
            String deviceFingerprint = fingerprintService.generateFingerprint(request);
            String fingerprintedToken = jwtService.generateTokenWithFingerprint(userDetails, deviceFingerprint);

            // Return response with fingerprinted token
            return AuthResponse.builder()
                    .token(fingerprintedToken)
                    .tokenType(response.getTokenType())
                    .expiresIn(response.getExpiresIn())
                    .user(response.getUser())
                    .build();
        } catch (Exception e) {
            log.error("Failed to add fingerprint to token: {}", e.getMessage());
            // Return original response if fingerprinting fails
            return response;
        }
    }

    private void setCookiesInResponse(
            AuthResponse authResponse,
            HttpServletRequest request,
            HttpServletResponse response) {

        try {
            // Generate refresh token
            String username = jwtService.extractUsername(authResponse.getToken());
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
            String refreshToken = jwtService.generateRefreshToken(userDetails);

            // Set cookies
            response.addHeader(HttpHeaders.SET_COOKIE,
                cookieService.createAccessTokenCookie(authResponse.getToken()).toString());
            response.addHeader(HttpHeaders.SET_COOKIE,
                cookieService.createRefreshTokenCookie(refreshToken).toString());

            log.debug("Tokens set in cookies successfully");
        } catch (Exception e) {
            log.error("Failed to set cookies: {}", e.getMessage());
        }
    }

    private AuthResponse.UserInfo buildUserInfo(User user) {
        return AuthResponse.UserInfo.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .fullName(user.getFullName())
                .role(user.getRole().name())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }
}
