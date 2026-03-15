package com.auth.service.controller;

import com.auth.service.dto.*;
import com.auth.service.entity.User;
import com.auth.service.enums.AuthenticationType;
import com.auth.service.factory.AuthenticationStrategyFactory;
import com.auth.service.service.*;
import com.auth.service.strategy.AuthenticationResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

@WebMvcTest(controllers = AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MultiAuthService authService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserDetailsService userDetailsService;

    @MockBean
    private DeviceFingerprintService fingerprintService;

    @MockBean
    private TokenBlacklistService blacklistService;

    @MockBean
    private CookieService cookieService;

    @MockBean
    private PasswordResetService passwordResetService;

    private User testUser;
    private AuthResponse authResponse;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .role(User.Role.SELLER)
                .emailVerified(true)
                .createdAt(LocalDateTime.now())
                .build();

        authResponse = AuthResponse.builder()
                .token("jwt-token")
                .tokenType("Bearer")
                .expiresIn(1800L)
                .user(AuthResponse.UserInfo.builder()
                        .id(1L)
                        .email("test@example.com")
                        .firstName("Test")
                        .lastName("User")
                        .fullName("Test User")
                        .role("SELLER")
                        .build())
                .build();
    }

    // ==================== REGISTER TESTS ====================

    @Test
    void shouldRegisterNewUser() throws Exception {
        // Given
        RegisterRequest registerRequest = RegisterRequest.builder()
                .email("test@example.com")
                .password("Password123")
                .confirmPassword("Password123")
                .firstName("Test")
                .lastName("User")
                .role(User.Role.SELLER)
                .authenticationType(AuthenticationType.EMAIL_PASSWORD)
                .build();

        AuthenticationResult result = AuthenticationResult.builder()
                .success(false)
                .message("Verification email sent")
                .build();

        when(authService.register(any(RegisterRequest.class))).thenReturn(result);

        // When/Then
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Verification email sent"));
    }

    @Test
    void shouldRegisterAndReturnAuthResponse() throws Exception {
        // Given
        RegisterRequest registerRequest = RegisterRequest.builder()
                .email("test@example.com")
                .password("Password123")
                .confirmPassword("Password123")
                .firstName("Test")
                .lastName("User")
                .role(User.Role.SELLER)
                .authenticationType(AuthenticationType.EMAIL_PASSWORD)
                .build();

        AuthenticationResult result = AuthenticationResult.builder()
                .success(true)
                .authResponse(authResponse)
                .build();

        when(authService.register(any(RegisterRequest.class))).thenReturn(result);

        // When/Then
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.user.email").value("test@example.com"));
    }

    // ==================== LOGIN TESTS ====================

    @Test
    void shouldLoginSuccessfully() throws Exception {
        // Given
        LoginRequest loginRequest = LoginRequest.builder()
                .email("test@example.com")
                .password("Password123")
                .authenticationType(AuthenticationType.EMAIL_PASSWORD)
                .build();

        when(authService.login(any(LoginRequest.class))).thenReturn(authResponse);
        when(jwtService.extractUsername("jwt-token")).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(fingerprintService.generateFingerprint(any())).thenReturn("fingerprint");
        when(jwtService.generateTokenWithFingerprint(any(), anyString())).thenReturn("jwt-token-with-fingerprint");

        // When/Then
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token-with-fingerprint"))
                .andExpect(jsonPath("$.user.email").value("test@example.com"));
    }

    // ==================== GOOGLE AUTH TESTS ====================

    @Test
    void shouldAuthenticateWithGoogle() throws Exception {
        // Given
        GoogleAuthRequest googleRequest = GoogleAuthRequest.builder()
                .idToken("google-id-token")
                .build();

        when(authService.loginWithGoogle(any(GoogleAuthRequest.class))).thenReturn(authResponse);
        when(jwtService.extractUsername("jwt-token")).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(fingerprintService.generateFingerprint(any())).thenReturn("fingerprint");
        when(jwtService.generateTokenWithFingerprint(any(), anyString())).thenReturn("jwt-token-with-fingerprint");

        // When/Then
        mockMvc.perform(post("/api/auth/google")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(googleRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token-with-fingerprint"));
    }

    // ==================== EMAIL VERIFICATION TESTS ====================

    @Test
    void shouldVerifyEmail() throws Exception {
        // Given
        EmailVerificationRequest verifyRequest = EmailVerificationRequest.builder()
                .email("test@example.com")
                .code("123456")
                .build();

        when(authService.verifyEmail(any(EmailVerificationRequest.class))).thenReturn(authResponse);
        when(jwtService.extractUsername("jwt-token")).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(fingerprintService.generateFingerprint(any())).thenReturn("fingerprint");
        when(jwtService.generateTokenWithFingerprint(any(), anyString())).thenReturn("jwt-token-with-fingerprint");

        // When/Then
        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token-with-fingerprint"))
                .andExpect(jsonPath("$.user.email").value("test@example.com"));
    }

    @Test
    void shouldResendVerificationCode() throws Exception {
        // Given
        ResendVerificationRequest resendRequest = ResendVerificationRequest.builder()
                .email("test@example.com")
                .build();

        when(authService.resendVerificationCode(any(ResendVerificationRequest.class)))
                .thenReturn("Verification code sent");

        // When/Then
        mockMvc.perform(post("/api/auth/resend-verification")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resendRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Verification code sent"));
    }

    // ==================== PASSWORD RESET TESTS ====================

    @Test
    void shouldInitiateForgotPassword() throws Exception {
        // Given
        PasswordResetRequestDTO resetRequest = PasswordResetRequestDTO.builder()
                .email("test@example.com")
                .build();

        when(passwordResetService.initiatePasswordReset("test@example.com"))
                .thenReturn("If an account exists with this email, a password reset link has been sent.");

        // When/Then
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("If an account exists with this email, a password reset link has been sent."));
    }

    @Test
    void shouldValidateResetToken() throws Exception {
        // Given
        ValidateResetTokenRequestDTO validateRequest = ValidateResetTokenRequestDTO.builder()
                .token("valid-token-123")
                .build();

        when(passwordResetService.validateResetToken("valid-token-123")).thenReturn(true);

        // When/Then
        mockMvc.perform(post("/api/auth/validate-reset-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.message").value("Token is valid"));
    }

    @Test
    void shouldResetPassword() throws Exception {
        // Given
        ResetPasswordRequestDTO resetPasswordRequest = ResetPasswordRequestDTO.builder()
                .token("valid-token-123")
                .newPassword("NewPassword123")
                .confirmPassword("NewPassword123")
                .build();

        when(passwordResetService.resetPassword("valid-token-123", "NewPassword123", "NewPassword123"))
                .thenReturn("Password has been reset successfully. You can now login with your new password.");

        // When/Then
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetPasswordRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password has been reset successfully. You can now login with your new password."));
    }

    // ==================== OTHER ENDPOINTS TESTS ====================

    @Test
    void shouldGetAuthTypes() throws Exception {
        // Given
        Map<AuthenticationType, AuthenticationStrategyFactory.AuthenticationInfo> authTypes = new HashMap<>();
        authTypes.put(AuthenticationType.EMAIL_PASSWORD,
                AuthenticationStrategyFactory.AuthenticationInfo.builder()
                        .type(AuthenticationType.EMAIL_PASSWORD)
                        .displayName("Email/Password authentication")
                        .supportsEmailVerification(true)
                        .requiresAdditionalSetup(false)
                        .available(true)
                        .build());

        when(authService.getAvailableAuthTypes()).thenReturn(authTypes);

        // When/Then
        mockMvc.perform(get("/api/auth/types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.EMAIL_PASSWORD.available").value(true));
    }

    @Test
    void shouldReturnHealthStatus() throws Exception {
        // When/Then
        mockMvc.perform(get("/api/auth/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("Multi-Authentication service is running"));
    }

    // ==================== TOKEN VALIDATION TESTS ====================

    @Test
    @WithMockUser
    void shouldValidateToken() throws Exception {
        // Given
        org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        testUser, null, testUser.getAuthorities());
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);

        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When/Then
        mockMvc.perform(get("/api/auth/validate-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(1800))
                .andExpect(jsonPath("$.user.email").value("test@example.com"))
                .andExpect(jsonPath("$.user.role").value("SELLER"));
    }

    @Test
    void shouldRejectValidateTokenWhenNotAuthenticated() throws Exception {
        // Given - No authentication in SecurityContext

        // When/Then
        mockMvc.perform(get("/api/auth/validate-token"))
                .andExpect(status().isUnauthorized());
    }

    // ==================== LOGOUT TESTS ====================

    @Test
    void shouldLogoutWithCookieToken() throws Exception {
        // Given
        String token = "valid-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.getRefreshTokenName()).thenReturn("refresh_token");
        when(cookieService.extractTokenFromCookie(any(), eq("access_token"))).thenReturn(token);
        when(cookieService.createDeleteCookie("access_token"))
                .thenReturn(org.springframework.http.ResponseCookie.from("access_token", "").maxAge(0).build());
        when(cookieService.createDeleteCookie("refresh_token"))
                .thenReturn(org.springframework.http.ResponseCookie.from("refresh_token", "").maxAge(0).build());

        // When/Then
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully"));

        verify(blacklistService).blacklistToken(token);
    }

    @Test
    void shouldLogoutWithAuthorizationHeader() throws Exception {
        // Given
        String token = "valid-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.getRefreshTokenName()).thenReturn("refresh_token");
        when(cookieService.extractTokenFromCookie(any(), eq("access_token"))).thenReturn(null);
        when(cookieService.createDeleteCookie("access_token"))
                .thenReturn(org.springframework.http.ResponseCookie.from("access_token", "").maxAge(0).build());
        when(cookieService.createDeleteCookie("refresh_token"))
                .thenReturn(org.springframework.http.ResponseCookie.from("refresh_token", "").maxAge(0).build());

        // When/Then
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully"));

        verify(blacklistService).blacklistToken(token);
    }

    @Test
    void shouldReturnBadRequestWhenNoTokenProvided() throws Exception {
        // Given
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(any(), eq("access_token"))).thenReturn(null);

        // When/Then
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("No token provided"));

        verify(blacklistService, never()).blacklistToken(anyString());
    }

    // ==================== DEBUG TOKEN TESTS ====================

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldDebugTokenWithCookie() throws Exception {
        // Given
        String token = "valid-token";
        org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        testUser, null, testUser.getAuthorities());
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);

        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(any(), eq("access_token"))).thenReturn(token);
        when(jwtService.extractUsername(token)).thenReturn("test@example.com");
        when(jwtService.extractAllClaims(token)).thenReturn(
                io.jsonwebtoken.Jwts.claims().add("sub", "test@example.com").build()
        );
        when(jwtService.isTokenExpired(token)).thenReturn(false);

        // When/Then
        mockMvc.perform(get("/api/auth/debug/token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("test@example.com"))
                .andExpect(jsonPath("$.isExpired").value(false))
                .andExpect(jsonPath("$.currentUser").exists())
                .andExpect(jsonPath("$.currentUser.email").value("test@example.com"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldDebugTokenWithAuthorizationHeader() throws Exception {
        // Given
        String token = "valid-token";
        org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        testUser, null, testUser.getAuthorities());
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);

        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(any(), eq("access_token"))).thenReturn(null);
        when(jwtService.extractUsername(token)).thenReturn("test@example.com");
        when(jwtService.extractAllClaims(token)).thenReturn(
                io.jsonwebtoken.Jwts.claims().add("sub", "test@example.com").build()
        );
        when(jwtService.isTokenExpired(token)).thenReturn(false);

        // When/Then
        mockMvc.perform(get("/api/auth/debug/token")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("test@example.com"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldReturnBadRequestWhenNoTokenInDebug() throws Exception {
        // Given
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(any(), eq("access_token"))).thenReturn(null);

        // When/Then
        mockMvc.perform(get("/api/auth/debug/token"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("No token provided"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldReturnBadRequestWhenInvalidTokenInDebug() throws Exception {
        // Given
        String token = "invalid-token";
        when(cookieService.getAccessTokenName()).thenReturn("access_token");
        when(cookieService.extractTokenFromCookie(any(), eq("access_token"))).thenReturn(token);
        when(jwtService.extractUsername(token)).thenThrow(new RuntimeException("Invalid token"));

        // When/Then
        mockMvc.perform(get("/api/auth/debug/token"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("Invalid token")));
    }

    // ==================== REFRESH TOKEN TESTS ====================

    @Test
    void shouldRefreshToken() throws Exception {
        // Given
        String refreshToken = "valid-refresh-token";
        String newAccessToken = "new-access-token";
        String newRefreshToken = "new-refresh-token";

        when(cookieService.getRefreshTokenName()).thenReturn("refresh_token");
        when(cookieService.extractTokenFromCookie(any(), eq("refresh_token"))).thenReturn(refreshToken);
        when(jwtService.extractUsernameIgnoringExpiration(refreshToken)).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(jwtService.isTokenValidIgnoringExpiration(refreshToken, testUser)).thenReturn(true);
        when(fingerprintService.generateFingerprint(any())).thenReturn("fingerprint");
        when(jwtService.generateTokenWithFingerprint(testUser, "fingerprint")).thenReturn(newAccessToken);
        when(jwtService.generateRefreshToken(testUser)).thenReturn(newRefreshToken);
        when(cookieService.createAccessTokenCookie(newAccessToken))
                .thenReturn(org.springframework.http.ResponseCookie.from("access_token", newAccessToken).build());
        when(cookieService.createRefreshTokenCookie(newRefreshToken))
                .thenReturn(org.springframework.http.ResponseCookie.from("refresh_token", newRefreshToken).build());
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When/Then
        mockMvc.perform(post("/api/auth/refresh-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(1800))
                .andExpect(jsonPath("$.user.email").value("test@example.com"));
    }

    @Test
    void shouldRejectRefreshTokenWhenNoTokenProvided() throws Exception {
        // Given
        when(cookieService.getRefreshTokenName()).thenReturn("refresh_token");
        when(cookieService.extractTokenFromCookie(any(), eq("refresh_token"))).thenReturn(null);

        // When/Then
        mockMvc.perform(post("/api/auth/refresh-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectRefreshTokenWhenTokenIsInvalid() throws Exception {
        // Given
        String refreshToken = "invalid-refresh-token";
        when(cookieService.getRefreshTokenName()).thenReturn("refresh_token");
        when(cookieService.extractTokenFromCookie(any(), eq("refresh_token"))).thenReturn(refreshToken);
        when(jwtService.extractUsernameIgnoringExpiration(refreshToken)).thenReturn("test@example.com");
        when(userDetailsService.loadUserByUsername("test@example.com")).thenReturn(testUser);
        when(jwtService.isTokenValidIgnoringExpiration(refreshToken, testUser)).thenReturn(false);

        // When/Then
        mockMvc.perform(post("/api/auth/refresh-token"))
                .andExpect(status().isUnauthorized());
    }
}
