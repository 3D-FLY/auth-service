package com.auth.service.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.time.LocalDateTime;
import java.util.Collections;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler globalExceptionHandler;

    @BeforeEach
    void setUp() {
        globalExceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    void shouldHandleEmailAlreadyExistsException() {
        // Given
        EmailAlreadyExistsException exception = new EmailAlreadyExistsException("test@example.com");

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleEmailAlreadyExists(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).contains("test@example.com");
        assertThat(response.getBody().getStatus()).isEqualTo(409);
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    @Test
    void shouldHandleInvalidCredentialsException() {
        // Given
        InvalidCredentialsException exception = new InvalidCredentialsException("Invalid username or password");

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleInvalidCredentials(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Invalid username or password");
        assertThat(response.getBody().getStatus()).isEqualTo(401);
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    @Test
    void shouldHandlePasswordMismatchException() {
        // Given
        PasswordMismatchException exception = new PasswordMismatchException("Passwords do not match");

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handlePasswordMismatch(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Passwords do not match");
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    @Test
    void shouldHandleUsernameNotFoundException() {
        // Given
        UsernameNotFoundException exception = new UsernameNotFoundException("user@example.com");

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleUsernameNotFound(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("User not found");
        assertThat(response.getBody().getStatus()).isEqualTo(404);
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    @Test
    void shouldHandleInvalidVerificationCodeException() {
        // Given
        InvalidVerificationCodeException exception = new InvalidVerificationCodeException("Invalid verification code");

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleInvalidVerificationCode(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Invalid verification code");
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    @Test
    void shouldHandleVerificationCodeExpiredException() {
        // Given
        VerificationCodeExpiredException exception = new VerificationCodeExpiredException("Verification code has expired");

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleVerificationCodeExpired(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Verification code has expired");
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    @Test
    void shouldHandleVerificationCodeNotFoundException() {
        // Given
        VerificationCodeNotFoundException exception = new VerificationCodeNotFoundException("Verification code not found");

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleVerificationCodeNotFound(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Verification code not found");
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    @Test
    void shouldHandleInvalidResetTokenException() {
        // Given
        InvalidResetTokenException exception = new InvalidResetTokenException("Invalid reset token");

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleInvalidResetToken(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Invalid reset token");
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    @Test
    void shouldHandleResetTokenExpiredException() {
        // Given
        ResetTokenExpiredException exception = new ResetTokenExpiredException("Reset token has expired");

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleResetTokenExpired(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Reset token has expired");
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    @Test
    void shouldHandleResetTokenNotFoundException() {
        // Given
        ResetTokenNotFoundException exception = new ResetTokenNotFoundException("Reset token not found");

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleResetTokenNotFound(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Reset token not found");
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    @Test
    void shouldHandleValidationExceptions() {
        // Given
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("user", "email", "Email is required");

        when(exception.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getAllErrors()).thenReturn(Collections.singletonList(fieldError));

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleValidationExceptions(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Validation failed");
        assertThat(response.getBody().getStatus()).isEqualTo(400);
        assertThat(response.getBody().getTimestamp()).isNotNull();
        assertThat(response.getBody().getDetails()).isNotNull();
        assertThat(response.getBody().getDetails()).containsEntry("email", "Email is required");
    }

    @Test
    void shouldHandleValidationExceptionsWithMultipleErrors() {
        // Given
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError1 = new FieldError("user", "email", "Email is required");
        FieldError fieldError2 = new FieldError("user", "password", "Password is required");

        when(exception.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getAllErrors()).thenReturn(java.util.Arrays.asList(fieldError1, fieldError2));

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleValidationExceptions(exception);

        // Then
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getDetails()).hasSize(2);
        assertThat(response.getBody().getDetails()).containsEntry("email", "Email is required");
        assertThat(response.getBody().getDetails()).containsEntry("password", "Password is required");
    }

    @Test
    void shouldHandleGenericException() {
        // Given
        Exception exception = new RuntimeException("Unexpected error");

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleGenericException(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Internal server error");
        assertThat(response.getBody().getStatus()).isEqualTo(500);
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    // Test ErrorResponse Builder

    @Test
    void shouldBuildErrorResponseWithAllFields() {
        // Given
        LocalDateTime now = LocalDateTime.now();
        java.util.Map<String, String> details = new java.util.HashMap<>();
        details.put("field", "error");

        // When
        GlobalExceptionHandler.ErrorResponse response = GlobalExceptionHandler.ErrorResponse.builder()
                .message("Test message")
                .status(400)
                .timestamp(now)
                .details(details)
                .build();

        // Then
        assertThat(response.getMessage()).isEqualTo("Test message");
        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getTimestamp()).isEqualTo(now);
        assertThat(response.getDetails()).isEqualTo(details);
    }

    @Test
    void shouldBuildErrorResponseWithoutDetails() {
        // Given
        LocalDateTime now = LocalDateTime.now();

        // When
        GlobalExceptionHandler.ErrorResponse response = GlobalExceptionHandler.ErrorResponse.builder()
                .message("Test message")
                .status(400)
                .timestamp(now)
                .build();

        // Then
        assertThat(response.getMessage()).isEqualTo("Test message");
        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getTimestamp()).isEqualTo(now);
        assertThat(response.getDetails()).isNull();
    }

    @Test
    void shouldChainBuilderMethods() {
        // When
        GlobalExceptionHandler.ErrorResponse.Builder builder = GlobalExceptionHandler.ErrorResponse.builder()
                .message("Test")
                .status(400)
                .timestamp(LocalDateTime.now());

        // Then
        assertThat(builder).isNotNull();

        GlobalExceptionHandler.ErrorResponse response = builder.build();
        assertThat(response).isNotNull();
        assertThat(response.getMessage()).isEqualTo("Test");
        assertThat(response.getStatus()).isEqualTo(400);
    }

    @Test
    void shouldReturnNullForUnsetFields() {
        // When
        GlobalExceptionHandler.ErrorResponse response = GlobalExceptionHandler.ErrorResponse.builder()
                .message("Test")
                .build();

        // Then
        assertThat(response.getMessage()).isEqualTo("Test");
        assertThat(response.getStatus()).isEqualTo(0); // default int value
        assertThat(response.getTimestamp()).isNull();
        assertThat(response.getDetails()).isNull();
    }

    @Test
    void shouldHandleEmptyExceptionMessage() {
        // Given
        InvalidCredentialsException exception = new InvalidCredentialsException("");

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleInvalidCredentials(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEmpty();
    }

    @Test
    void shouldHandleNullExceptionMessage() {
        // Given
        InvalidCredentialsException exception = new InvalidCredentialsException(null);

        // When
        ResponseEntity<GlobalExceptionHandler.ErrorResponse> response =
                globalExceptionHandler.handleInvalidCredentials(exception);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isNull();
    }
}
