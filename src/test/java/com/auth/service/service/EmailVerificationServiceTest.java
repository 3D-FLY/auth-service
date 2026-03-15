package com.auth.service.service;

import com.auth.service.entity.EmailVerification;
import com.auth.service.entity.User;
import com.auth.service.exception.InvalidVerificationCodeException;
import com.auth.service.exception.VerificationCodeExpiredException;
import com.auth.service.exception.VerificationCodeNotFoundException;
import com.auth.service.repository.EmailVerificationRepository;
import com.auth.service.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    @Mock
    private EmailVerificationRepository verificationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private IEmailService emailService;

    @InjectMocks
    private EmailVerificationService emailVerificationService;

    private User testUser;
    private EmailVerification testVerification;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .emailVerified(false)
                .build();

        testVerification = EmailVerification.builder()
                .id(1L)
                .email("test@example.com")
                .code("123456")
                .createdAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusMinutes(15))
                .verified(false)
                .attempts(0)
                .build();
    }

    @Test
    void shouldSendVerificationCode() {
        // Given
        ArgumentCaptor<EmailVerification> verificationCaptor = ArgumentCaptor.forClass(EmailVerification.class);

        // When
        emailVerificationService.sendVerificationCode("test@example.com", "Test");

        // Then
        verify(verificationRepository).deleteAllByEmail("test@example.com");
        verify(verificationRepository).save(verificationCaptor.capture());
        verify(emailService).sendVerificationEmail(eq("test@example.com"), anyString(), eq("Test"));

        EmailVerification savedVerification = verificationCaptor.getValue();
        assertThat(savedVerification.getEmail()).isEqualTo("test@example.com");
        assertThat(savedVerification.getCode()).matches("\\d{6}");
        assertThat(savedVerification.getExpiresAt()).isAfter(LocalDateTime.now());
        assertThat(savedVerification.getVerified()).isFalse();
        assertThat(savedVerification.getAttempts()).isEqualTo(0);
    }

    @Test
    void shouldGenerateSixDigitCode() {
        // Given
        ArgumentCaptor<EmailVerification> verificationCaptor = ArgumentCaptor.forClass(EmailVerification.class);

        // When
        emailVerificationService.sendVerificationCode("test@example.com", "Test");

        // Then
        verify(verificationRepository).save(verificationCaptor.capture());
        String code = verificationCaptor.getValue().getCode();
        assertThat(code).matches("^\\d{6}$");
        assertThat(Integer.parseInt(code)).isBetween(0, 999999);
    }

    @Test
    void shouldResendVerificationCodeForUnverifiedUser() {
        // Given
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));

        // When
        emailVerificationService.resendVerificationCode("test@example.com");

        // Then
        verify(verificationRepository).deleteAllByEmail("test@example.com");
        verify(verificationRepository).save(any(EmailVerification.class));
        verify(emailService).sendVerificationEmail(eq("test@example.com"), anyString(), eq("Test"));
    }

    @Test
    void shouldThrowExceptionWhenResendingForNonExistentUser() {
        // Given
        when(userRepository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> emailVerificationService.resendVerificationCode("nonexistent@example.com"))
                .isInstanceOf(VerificationCodeNotFoundException.class)
                .hasMessageContaining("User not found");
    }

    @Test
    void shouldThrowExceptionWhenResendingForAlreadyVerifiedUser() {
        // Given
        testUser.setEmailVerified(true);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));

        // When/Then
        assertThatThrownBy(() -> emailVerificationService.resendVerificationCode("test@example.com"))
                .isInstanceOf(InvalidVerificationCodeException.class)
                .hasMessageContaining("Email is already verified");
    }

    @Test
    void shouldVerifyCodeSuccessfully() {
        // Given
        when(verificationRepository.findByEmailAndCodeAndVerifiedFalse("test@example.com", "123456"))
                .thenReturn(Optional.of(testVerification));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));

        // When
        boolean result = emailVerificationService.verifyCode("test@example.com", "123456");

        // Then
        assertThat(result).isTrue();
        verify(verificationRepository).save(testVerification);
        verify(userRepository).save(testUser);
        verify(emailService).sendWelcomeEmail("test@example.com", "Test");
        assertThat(testVerification.getVerified()).isTrue();
        assertThat(testUser.getEmailVerified()).isTrue();
        assertThat(testUser.getEmailVerifiedAt()).isNotNull();
    }

    @Test
    void shouldThrowExceptionForInvalidVerificationCode() {
        // Given
        when(verificationRepository.findByEmailAndCodeAndVerifiedFalse("test@example.com", "999999"))
                .thenReturn(Optional.empty());
        when(verificationRepository.findTopByEmailAndVerifiedFalseOrderByCreatedAtDesc("test@example.com"))
                .thenReturn(Optional.of(testVerification));

        // When/Then
        assertThatThrownBy(() -> emailVerificationService.verifyCode("test@example.com", "999999"))
                .isInstanceOf(VerificationCodeNotFoundException.class)
                .hasMessageContaining("Invalid verification code");

        verify(verificationRepository).save(testVerification);
        assertThat(testVerification.getAttempts()).isEqualTo(1);
    }

    @Test
    void shouldThrowExceptionForExpiredVerificationCode() {
        // Given
        EmailVerification expiredVerification = EmailVerification.builder()
                .email("test@example.com")
                .code("123456")
                .createdAt(LocalDateTime.now().minusHours(1))
                .expiresAt(LocalDateTime.now().minusMinutes(1))
                .verified(false)
                .attempts(0)
                .build();

        when(verificationRepository.findByEmailAndCodeAndVerifiedFalse("test@example.com", "123456"))
                .thenReturn(Optional.of(expiredVerification));

        // When/Then
        assertThatThrownBy(() -> emailVerificationService.verifyCode("test@example.com", "123456"))
                .isInstanceOf(VerificationCodeExpiredException.class)
                .hasMessageContaining("Verification code has expired");
    }

    @Test
    void shouldThrowExceptionWhenMaxAttemptsExceeded() {
        // Given
        testVerification.setAttempts(5);
        when(verificationRepository.findByEmailAndCodeAndVerifiedFalse("test@example.com", "123456"))
                .thenReturn(Optional.of(testVerification));

        // When/Then
        assertThatThrownBy(() -> emailVerificationService.verifyCode("test@example.com", "123456"))
                .isInstanceOf(InvalidVerificationCodeException.class)
                .hasMessageContaining("Too many failed attempts");
    }

    @Test
    void shouldIncrementAttemptsOnInvalidCode() {
        // Given
        when(verificationRepository.findByEmailAndCodeAndVerifiedFalse("test@example.com", "999999"))
                .thenReturn(Optional.empty());
        when(verificationRepository.findTopByEmailAndVerifiedFalseOrderByCreatedAtDesc("test@example.com"))
                .thenReturn(Optional.of(testVerification));

        // When
        try {
            emailVerificationService.verifyCode("test@example.com", "999999");
        } catch (VerificationCodeNotFoundException e) {
            // Expected
        }

        // Then
        ArgumentCaptor<EmailVerification> verificationCaptor = ArgumentCaptor.forClass(EmailVerification.class);
        verify(verificationRepository).save(verificationCaptor.capture());
        assertThat(verificationCaptor.getValue().getAttempts()).isEqualTo(1);
    }

    @Test
    void shouldThrowExceptionWhenMaxAttemptsExceededOnInvalidCode() {
        // Given
        testVerification.setAttempts(4); // One more attempt will exceed max (5)
        when(verificationRepository.findByEmailAndCodeAndVerifiedFalse("test@example.com", "999999"))
                .thenReturn(Optional.empty());
        when(verificationRepository.findTopByEmailAndVerifiedFalseOrderByCreatedAtDesc("test@example.com"))
                .thenReturn(Optional.of(testVerification));

        // When/Then
        assertThatThrownBy(() -> emailVerificationService.verifyCode("test@example.com", "999999"))
                .isInstanceOf(InvalidVerificationCodeException.class)
                .hasMessageContaining("Too many failed attempts");
    }

    @Test
    void shouldHandleVerificationWhenUserNotFoundAfterCodeVerification() {
        // Given
        when(verificationRepository.findByEmailAndCodeAndVerifiedFalse("test@example.com", "123456"))
                .thenReturn(Optional.of(testVerification));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());

        // When
        boolean result = emailVerificationService.verifyCode("test@example.com", "123456");

        // Then
        assertThat(result).isTrue();
        verify(verificationRepository).save(testVerification);
        verify(emailService, never()).sendWelcomeEmail(anyString(), anyString());
        assertThat(testVerification.getVerified()).isTrue();
    }

    @Test
    void shouldCleanupExpiredVerifications() {
        // When
        emailVerificationService.cleanupExpiredVerifications();

        // Then
        verify(verificationRepository).deleteExpiredVerifications(any(LocalDateTime.class));
    }

    @Test
    void shouldDeletePreviousVerificationCodesBeforeSendingNew() {
        // When
        emailVerificationService.sendVerificationCode("test@example.com", "Test");

        // Then
        verify(verificationRepository).deleteAllByEmail("test@example.com");
    }

    @Test
    void shouldSetCorrectExpirationTime() {
        // Given
        ArgumentCaptor<EmailVerification> verificationCaptor = ArgumentCaptor.forClass(EmailVerification.class);

        // When
        emailVerificationService.sendVerificationCode("test@example.com", "Test");

        // Then
        verify(verificationRepository).save(verificationCaptor.capture());
        EmailVerification savedVerification = verificationCaptor.getValue();
        LocalDateTime expiresAt = savedVerification.getExpiresAt();
        LocalDateTime expectedExpiry = LocalDateTime.now().plusMinutes(15);

        assertThat(expiresAt).isBetween(
                expectedExpiry.minusSeconds(5),
                expectedExpiry.plusSeconds(5)
        );
    }
}
