package com.auth.service.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private MimeMessage mimeMessage;

    @Captor
    private ArgumentCaptor<MimeMessage> messageCaptor;

    private EmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new EmailService(mailSender);
        ReflectionTestUtils.setField(emailService, "fromEmail", "noreply@authservice.com");
        ReflectionTestUtils.setField(emailService, "appName", "Authentication Service");
        ReflectionTestUtils.setField(emailService, "frontendUrl", "http://localhost:3000");
    }

    // ==================== VERIFICATION EMAIL TESTS ====================

    @Test
    void shouldSendVerificationEmail() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendVerificationEmail("test@example.com", "123456", "Test");

        // Then
        verify(mailSender).createMimeMessage();
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void shouldSendVerificationEmailWithDifferentCode() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendVerificationEmail("user@domain.com", "999999", "John");

        // Then
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void shouldThrowExceptionWhenVerificationEmailFails() {
        // Given
        when(mailSender.createMimeMessage()).thenThrow(new RuntimeException("Mail server error"));

        // When/Then
        assertThatThrownBy(() ->
                emailService.sendVerificationEmail("test@example.com", "123456", "Test"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to send verification email");
    }

    @Test
    void shouldSendVerificationEmailWithNullFirstName() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendVerificationEmail("test@example.com", "123456", null);

        // Then
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void shouldSendVerificationEmailWithSpecialCharacters() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendVerificationEmail("test+special@example.com", "123456", "O'Brien-Smith");

        // Then
        verify(mailSender).send(mimeMessage);
    }

    // ==================== WELCOME EMAIL TESTS ====================

    @Test
    void shouldSendWelcomeEmail() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendWelcomeEmail("test@example.com", "Test");

        // Then
        verify(mailSender).createMimeMessage();
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void shouldSendWelcomeEmailWithDifferentUser() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendWelcomeEmail("user@domain.com", "John Doe");

        // Then
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void shouldNotThrowExceptionWhenWelcomeEmailFails() {
        // Given
        when(mailSender.createMimeMessage()).thenThrow(new RuntimeException("Mail server error"));

        // When/Then - Welcome email failures are caught and not rethrown
        assertThatNoException().isThrownBy(() ->
                emailService.sendWelcomeEmail("test@example.com", "Test"));
    }

    @Test
    void shouldSendWelcomeEmailWithNullFirstName() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendWelcomeEmail("test@example.com", null);

        // Then
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void shouldSendWelcomeEmailWithLongName() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendWelcomeEmail("test@example.com", "Alexander Hamilton Johnson III");

        // Then
        verify(mailSender).send(mimeMessage);
    }

    // ==================== PASSWORD RESET EMAIL TESTS ====================

    @Test
    void shouldSendPasswordResetEmail() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendPasswordResetEmail("test@example.com", "550e8400-e29b-41d4-a716-446655440000", "Test");

        // Then
        verify(mailSender).createMimeMessage();
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void shouldSendPasswordResetEmailWithDifferentToken() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendPasswordResetEmail("user@domain.com", "123e4567-e89b-12d3-a456-426614174000", "John");

        // Then
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void shouldThrowExceptionWhenPasswordResetEmailFails() {
        // Given
        when(mailSender.createMimeMessage()).thenThrow(new RuntimeException("Mail server error"));

        // When/Then
        assertThatThrownBy(() ->
                emailService.sendPasswordResetEmail("test@example.com", "token123", "Test"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to send password reset email");
    }

    @Test
    void shouldSendPasswordResetEmailWithNullFirstName() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendPasswordResetEmail("test@example.com", "token123", null);

        // Then
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void shouldSendPasswordResetEmailWithCustomFrontendUrl() {
        // Given
        ReflectionTestUtils.setField(emailService, "frontendUrl", "https://example.com");
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendPasswordResetEmail("test@example.com", "token123", "Test");

        // Then
        verify(mailSender).send(mimeMessage);
    }

    // ==================== CONFIGURATION TESTS ====================

    @Test
    void shouldUseCustomFromEmail() {
        // Given
        ReflectionTestUtils.setField(emailService, "fromEmail", "custom@example.com");
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendVerificationEmail("test@example.com", "123456", "Test");

        // Then
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void shouldUseCustomAppName() {
        // Given
        ReflectionTestUtils.setField(emailService, "appName", "Custom App");
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendWelcomeEmail("test@example.com", "Test");

        // Then
        verify(mailSender).send(mimeMessage);
    }

    // ==================== MULTIPLE EMAILS TESTS ====================

    @Test
    void shouldSendMultipleEmailsInSequence() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When
        emailService.sendVerificationEmail("test1@example.com", "111111", "User1");
        emailService.sendWelcomeEmail("test2@example.com", "User2");
        emailService.sendPasswordResetEmail("test3@example.com", "token123", "User3");

        // Then
        verify(mailSender, times(3)).send(mimeMessage);
    }

    // ==================== ERROR HANDLING TESTS ====================

    @Test
    void shouldHandleCreateMessageException() {
        // Given
        when(mailSender.createMimeMessage()).thenThrow(new RuntimeException("Cannot create message"));

        // When/Then
        assertThatThrownBy(() ->
                emailService.sendVerificationEmail("test@example.com", "123456", "Test"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to send verification email");
    }

    @Test
    void shouldHandleSendFailure() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new RuntimeException("Send failed")).when(mailSender).send(any(MimeMessage.class));

        // When/Then
        assertThatThrownBy(() ->
                emailService.sendVerificationEmail("test@example.com", "123456", "Test"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to send verification email");
    }

    @Test
    void shouldHandleWelcomeEmailFailureGracefully() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new RuntimeException("Send failed")).when(mailSender).send(any(MimeMessage.class));

        // When/Then - Welcome email failures should not throw
        assertThatNoException().isThrownBy(() ->
                emailService.sendWelcomeEmail("test@example.com", "Test"));
    }

    // ==================== EDGE CASES ====================

    @Test
    void shouldHandleInvalidEmailAddress() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When/Then - Empty email address should cause exception
        assertThatThrownBy(() ->
                emailService.sendVerificationEmail("", "123456", "Test"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to send verification email");
    }

    @Test
    void shouldHandleVeryLongVerificationCode() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        String longCode = "123456789012345678901234567890";

        // When
        emailService.sendVerificationEmail("test@example.com", longCode, "Test");

        // Then
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void shouldHandleVeryLongResetToken() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        String longToken = "550e8400-e29b-41d4-a716-446655440000-extra-long-token-data";

        // When
        emailService.sendPasswordResetEmail("test@example.com", longToken, "Test");

        // Then
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void shouldHandleSpecialCharactersInAllFields() {
        // Given
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // When/Then
        assertThatNoException().isThrownBy(() -> {
            emailService.sendVerificationEmail("test+tag@example.co.uk", "!@#$%^", "François O'Brien");
            emailService.sendWelcomeEmail("user.name+tag@example.com", "José María");
            emailService.sendPasswordResetEmail("admin@example.org", "token-with-dashes", "李明");
        });
    }
}
