package com.auth.service.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatNoException;

@ExtendWith(MockitoExtension.class)
class MockEmailServiceTest {

    private MockEmailService mockEmailService;

    @BeforeEach
    void setUp() {
        mockEmailService = new MockEmailService();
    }

    @Test
    void shouldSendVerificationEmail() {
        // When/Then
        assertThatNoException().isThrownBy(() ->
                mockEmailService.sendVerificationEmail(
                        "test@example.com",
                        "123456",
                        "Test"));
    }

    @Test
    void shouldSendVerificationEmailWithLongCode() {
        // When/Then
        assertThatNoException().isThrownBy(() ->
                mockEmailService.sendVerificationEmail(
                        "user@domain.com",
                        "999999",
                        "John"));
    }

    @Test
    void shouldSendVerificationEmailWithNullFirstName() {
        // When/Then
        assertThatNoException().isThrownBy(() ->
                mockEmailService.sendVerificationEmail(
                        "test@example.com",
                        "123456",
                        null));
    }

    @Test
    void shouldSendWelcomeEmail() {
        // When/Then
        assertThatNoException().isThrownBy(() ->
                mockEmailService.sendWelcomeEmail(
                        "test@example.com",
                        "Test"));
    }

    @Test
    void shouldSendWelcomeEmailWithLongName() {
        // When/Then
        assertThatNoException().isThrownBy(() ->
                mockEmailService.sendWelcomeEmail(
                        "user@domain.com",
                        "Alexander Hamilton Johnson III"));
    }

    @Test
    void shouldSendWelcomeEmailWithNullFirstName() {
        // When/Then
        assertThatNoException().isThrownBy(() ->
                mockEmailService.sendWelcomeEmail(
                        "test@example.com",
                        null));
    }

    @Test
    void shouldSendPasswordResetEmail() {
        // When/Then
        assertThatNoException().isThrownBy(() ->
                mockEmailService.sendPasswordResetEmail(
                        "test@example.com",
                        "550e8400-e29b-41d4-a716-446655440000",
                        "Test"));
    }

    @Test
    void shouldSendPasswordResetEmailWithDifferentToken() {
        // When/Then
        assertThatNoException().isThrownBy(() ->
                mockEmailService.sendPasswordResetEmail(
                        "user@domain.com",
                        "123e4567-e89b-12d3-a456-426614174000",
                        "John"));
    }

    @Test
    void shouldSendPasswordResetEmailWithNullFirstName() {
        // When/Then
        assertThatNoException().isThrownBy(() ->
                mockEmailService.sendPasswordResetEmail(
                        "test@example.com",
                        "550e8400-e29b-41d4-a716-446655440000",
                        null));
    }

    @Test
    void shouldSendMultipleEmailsInSequence() {
        // When/Then
        assertThatNoException().isThrownBy(() -> {
            mockEmailService.sendVerificationEmail("test1@example.com", "111111", "User1");
            mockEmailService.sendWelcomeEmail("test2@example.com", "User2");
            mockEmailService.sendPasswordResetEmail("test3@example.com", "token123", "User3");
            mockEmailService.sendVerificationEmail("test4@example.com", "222222", "User4");
        });
    }

    @Test
    void shouldHandleSpecialCharactersInEmail() {
        // When/Then
        assertThatNoException().isThrownBy(() ->
                mockEmailService.sendVerificationEmail(
                        "test+special@example.com",
                        "123456",
                        "Test User"));
    }

    @Test
    void shouldHandleSpecialCharactersInName() {
        // When/Then
        assertThatNoException().isThrownBy(() ->
                mockEmailService.sendWelcomeEmail(
                        "test@example.com",
                        "O'Brien-Smith"));
    }

    @Test
    void shouldHandleEmptyStrings() {
        // When/Then
        assertThatNoException().isThrownBy(() -> {
            mockEmailService.sendVerificationEmail("", "", "");
            mockEmailService.sendWelcomeEmail("", "");
            mockEmailService.sendPasswordResetEmail("", "", "");
        });
    }
}
