package com.auth.service.service;

import com.auth.service.entity.PasswordResetToken;
import com.auth.service.entity.User;
import com.auth.service.exception.InvalidCredentialsException;
import com.auth.service.exception.PasswordMismatchException;
import com.auth.service.exception.ResetTokenExpiredException;
import com.auth.service.exception.ResetTokenNotFoundException;
import com.auth.service.repository.PasswordResetTokenRepository;
import com.auth.service.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private PasswordResetTokenRepository resetTokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private IEmailService emailService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenBlacklistService tokenBlacklistService;

    @InjectMocks
    private PasswordResetService passwordResetService;

    private User testUser;
    private PasswordResetToken testToken;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .password("encodedPassword")
                .build();

        testToken = PasswordResetToken.builder()
                .id(1L)
                .email("test@example.com")
                .token("valid-token-123")
                .createdAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusHours(1))
                .used(false)
                .build();
    }

    @Test
    void shouldInitiatePasswordResetForExistingUser() {
        // Given
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(resetTokenRepository.save(any(PasswordResetToken.class))).thenReturn(testToken);

        // When
        String result = passwordResetService.initiatePasswordReset("test@example.com");

        // Then
        assertThat(result).contains("If an account exists with this email");
        verify(resetTokenRepository).deleteAllByEmail("test@example.com");
        verify(resetTokenRepository).save(any(PasswordResetToken.class));
        verify(emailService).sendPasswordResetEmail(eq("test@example.com"), anyString(), eq("Test"));
    }

    @Test
    void shouldNotRevealNonExistentEmailWhenInitiatingReset() {
        // Given
        when(userRepository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());

        // When
        String result = passwordResetService.initiatePasswordReset("nonexistent@example.com");

        // Then
        assertThat(result).contains("If an account exists with this email");
        verify(resetTokenRepository, never()).save(any());
        verify(emailService, never()).sendPasswordResetEmail(anyString(), anyString(), anyString());
    }

    @Test
    void shouldGenerateUUIDTokenWhenInitiatingReset() {
        // Given
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);

        // When
        passwordResetService.initiatePasswordReset("test@example.com");

        // Then
        verify(resetTokenRepository).save(tokenCaptor.capture());
        PasswordResetToken savedToken = tokenCaptor.getValue();
        assertThat(savedToken.getToken()).isNotNull();
        assertThat(savedToken.getToken()).matches("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
        assertThat(savedToken.getExpiresAt()).isAfter(LocalDateTime.now());
        assertThat(savedToken.getUsed()).isFalse();
    }

    @Test
    void shouldValidateResetTokenSuccessfully() {
        // Given
        when(resetTokenRepository.findByTokenAndUsedFalse("valid-token-123"))
                .thenReturn(Optional.of(testToken));

        // When
        boolean result = passwordResetService.validateResetToken("valid-token-123");

        // Then
        assertThat(result).isTrue();
    }

    @Test
    void shouldThrowExceptionForInvalidToken() {
        // Given
        when(resetTokenRepository.findByTokenAndUsedFalse("invalid-token"))
                .thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> passwordResetService.validateResetToken("invalid-token"))
                .isInstanceOf(ResetTokenNotFoundException.class)
                .hasMessageContaining("Invalid or expired reset token");
    }

    @Test
    void shouldThrowExceptionForExpiredToken() {
        // Given
        PasswordResetToken expiredToken = PasswordResetToken.builder()
                .token("expired-token")
                .email("test@example.com")
                .createdAt(LocalDateTime.now().minusHours(2))
                .expiresAt(LocalDateTime.now().minusHours(1))
                .used(false)
                .build();

        when(resetTokenRepository.findByTokenAndUsedFalse("expired-token"))
                .thenReturn(Optional.of(expiredToken));

        // When/Then
        assertThatThrownBy(() -> passwordResetService.validateResetToken("expired-token"))
                .isInstanceOf(ResetTokenExpiredException.class)
                .hasMessageContaining("Reset token has expired");
    }

    @Test
    void shouldResetPasswordSuccessfully() {
        // Given
        when(resetTokenRepository.findByTokenAndUsedFalse("valid-token-123"))
                .thenReturn(Optional.of(testToken));
        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(testUser));
        when(passwordEncoder.encode("NewPassword123"))
                .thenReturn("encodedNewPassword");

        // When
        String result = passwordResetService.resetPassword("valid-token-123", "NewPassword123", "NewPassword123");

        // Then
        assertThat(result).contains("Password has been reset successfully");
        verify(passwordEncoder).encode("NewPassword123");
        verify(userRepository).save(testUser);
        verify(resetTokenRepository).save(testToken);
        assertThat(testToken.getUsed()).isTrue();
    }

    @Test
    void shouldThrowExceptionWhenPasswordsDoNotMatch() {
        // When/Then
        assertThatThrownBy(() ->
                passwordResetService.resetPassword("valid-token-123", "Password1", "Password2"))
                .isInstanceOf(PasswordMismatchException.class)
                .hasMessageContaining("Passwords do not match");

        verify(resetTokenRepository, never()).findByTokenAndUsedFalse(anyString());
    }

    @Test
    void shouldThrowExceptionForWeakPassword() {
        // When/Then
        assertThatThrownBy(() ->
                passwordResetService.resetPassword("valid-token-123", "weak", "weak"))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Password must be at least 8 characters");
    }

    @Test
    void shouldThrowExceptionWhenResetPasswordWithInvalidToken() {
        // Given
        when(resetTokenRepository.findByTokenAndUsedFalse("invalid-token"))
                .thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() ->
                passwordResetService.resetPassword("invalid-token", "NewPassword123", "NewPassword123"))
                .isInstanceOf(ResetTokenNotFoundException.class);
    }

    @Test
    void shouldThrowExceptionWhenResetPasswordWithExpiredToken() {
        // Given
        PasswordResetToken expiredToken = PasswordResetToken.builder()
                .token("expired-token")
                .email("test@example.com")
                .createdAt(LocalDateTime.now().minusHours(2))
                .expiresAt(LocalDateTime.now().minusHours(1))
                .used(false)
                .build();

        when(resetTokenRepository.findByTokenAndUsedFalse("expired-token"))
                .thenReturn(Optional.of(expiredToken));

        // When/Then
        assertThatThrownBy(() ->
                passwordResetService.resetPassword("expired-token", "NewPassword123", "NewPassword123"))
                .isInstanceOf(ResetTokenExpiredException.class);
    }

    @Test
    void shouldThrowExceptionWhenUserNotFoundDuringReset() {
        // Given
        when(resetTokenRepository.findByTokenAndUsedFalse("valid-token-123"))
                .thenReturn(Optional.of(testToken));
        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() ->
                passwordResetService.resetPassword("valid-token-123", "NewPassword123", "NewPassword123"))
                .isInstanceOf(ResetTokenNotFoundException.class)
                .hasMessageContaining("User not found");
    }

    @Test
    void shouldMarkAllTokensAsUsedAfterSuccessfulReset() {
        // Given
        when(resetTokenRepository.findByTokenAndUsedFalse("valid-token-123"))
                .thenReturn(Optional.of(testToken));
        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(testUser));
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");

        // When
        passwordResetService.resetPassword("valid-token-123", "NewPassword123", "NewPassword123");

        // Then
        verify(resetTokenRepository).markAllAsUsedByEmail("test@example.com");
    }

    @Test
    void shouldCleanupExpiredTokens() {
        // Given
        when(resetTokenRepository.count()).thenReturn(10L, 5L);

        // When
        passwordResetService.cleanupExpiredTokens();

        // Then
        verify(resetTokenRepository).deleteExpiredTokens(any(LocalDateTime.class));
    }
}
