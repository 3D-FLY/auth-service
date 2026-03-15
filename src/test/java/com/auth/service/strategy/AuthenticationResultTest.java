package com.auth.service.strategy;

import com.auth.service.dto.AuthResponse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class AuthenticationResultTest {

    @Test
    void shouldCreateSuccessResult() {
        // Given
        AuthResponse authResponse = AuthResponse.builder()
                .token("jwt-token")
                .tokenType("Bearer")
                .expiresIn(1800L)
                .build();

        // When
        AuthenticationResult result = AuthenticationResult.success(authResponse);

        // Then
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getAuthResponse()).isEqualTo(authResponse);
        assertThat(result.getMessage()).isNull();
        assertThat(result.isRequiresEmailVerification()).isFalse();
        assertThat(result.isRequiresAdditionalSetup()).isFalse();
    }

    @Test
    void shouldCreateRequiresVerificationResult() {
        // When
        AuthenticationResult result = AuthenticationResult.requiresVerification("Email verification required");

        // Then
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getMessage()).isEqualTo("Email verification required");
        assertThat(result.getAuthResponse()).isNull();
        assertThat(result.isRequiresEmailVerification()).isTrue();
        assertThat(result.isRequiresAdditionalSetup()).isFalse();
    }

    @Test
    void shouldCreateRequiresSetupResult() {
        // When
        AuthenticationResult result = AuthenticationResult.requiresSetup("Additional setup required");

        // Then
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getMessage()).isEqualTo("Additional setup required");
        assertThat(result.getAuthResponse()).isNull();
        assertThat(result.isRequiresEmailVerification()).isFalse();
        assertThat(result.isRequiresAdditionalSetup()).isTrue();
    }

    @Test
    void shouldCreateFailureResult() {
        // When
        AuthenticationResult result = AuthenticationResult.failure("Authentication failed");

        // Then
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getMessage()).isEqualTo("Authentication failed");
        assertThat(result.getAuthResponse()).isNull();
        assertThat(result.isRequiresEmailVerification()).isFalse();
        assertThat(result.isRequiresAdditionalSetup()).isFalse();
    }

    @Test
    void shouldBuildWithBuilder() {
        // Given
        AuthResponse authResponse = AuthResponse.builder()
                .token("jwt-token")
                .build();

        // When
        AuthenticationResult result = AuthenticationResult.builder()
                .success(true)
                .message("Success message")
                .authResponse(authResponse)
                .requiresEmailVerification(false)
                .requiresAdditionalSetup(false)
                .build();

        // Then
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getMessage()).isEqualTo("Success message");
        assertThat(result.getAuthResponse()).isEqualTo(authResponse);
        assertThat(result.isRequiresEmailVerification()).isFalse();
        assertThat(result.isRequiresAdditionalSetup()).isFalse();
    }

    @Test
    void shouldCreateWithNoArgsConstructor() {
        // When
        AuthenticationResult result = new AuthenticationResult();

        // Then
        assertThat(result).isNotNull();
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getMessage()).isNull();
        assertThat(result.getAuthResponse()).isNull();
        assertThat(result.isRequiresEmailVerification()).isFalse();
        assertThat(result.isRequiresAdditionalSetup()).isFalse();
    }

    @Test
    void shouldCreateWithAllArgsConstructor() {
        // Given
        AuthResponse authResponse = AuthResponse.builder()
                .token("jwt-token")
                .build();

        // When
        AuthenticationResult result = new AuthenticationResult(
                true,
                "Success",
                authResponse,
                false,
                false
        );

        // Then
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getMessage()).isEqualTo("Success");
        assertThat(result.getAuthResponse()).isEqualTo(authResponse);
        assertThat(result.isRequiresEmailVerification()).isFalse();
        assertThat(result.isRequiresAdditionalSetup()).isFalse();
    }

    @Test
    void shouldSetAndGetFields() {
        // Given
        AuthenticationResult result = new AuthenticationResult();
        AuthResponse authResponse = AuthResponse.builder()
                .token("jwt-token")
                .build();

        // When
        result.setSuccess(true);
        result.setMessage("Test message");
        result.setAuthResponse(authResponse);
        result.setRequiresEmailVerification(true);
        result.setRequiresAdditionalSetup(true);

        // Then
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getMessage()).isEqualTo("Test message");
        assertThat(result.getAuthResponse()).isEqualTo(authResponse);
        assertThat(result.isRequiresEmailVerification()).isTrue();
        assertThat(result.isRequiresAdditionalSetup()).isTrue();
    }

    @Test
    void shouldBuildWithDefaultValues() {
        // When
        AuthenticationResult result = AuthenticationResult.builder()
                .build();

        // Then
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getMessage()).isNull();
        assertThat(result.getAuthResponse()).isNull();
        assertThat(result.isRequiresEmailVerification()).isFalse();
        assertThat(result.isRequiresAdditionalSetup()).isFalse();
    }

    @Test
    void shouldHandleNullAuthResponse() {
        // When
        AuthenticationResult result = AuthenticationResult.success(null);

        // Then
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getAuthResponse()).isNull();
    }

    @Test
    void shouldHandleNullMessages() {
        // When
        AuthenticationResult result1 = AuthenticationResult.requiresVerification(null);
        AuthenticationResult result2 = AuthenticationResult.requiresSetup(null);
        AuthenticationResult result3 = AuthenticationResult.failure(null);

        // Then
        assertThat(result1.getMessage()).isNull();
        assertThat(result2.getMessage()).isNull();
        assertThat(result3.getMessage()).isNull();
    }

    @Test
    void shouldHandleEmptyMessages() {
        // When
        AuthenticationResult result1 = AuthenticationResult.requiresVerification("");
        AuthenticationResult result2 = AuthenticationResult.requiresSetup("");
        AuthenticationResult result3 = AuthenticationResult.failure("");

        // Then
        assertThat(result1.getMessage()).isEmpty();
        assertThat(result2.getMessage()).isEmpty();
        assertThat(result3.getMessage()).isEmpty();
    }

    // ==================== ADDITIONAL LOMBOK METHOD TESTS ====================

    @Test
    void shouldTestEqualsWithSameObject() {
        // Given
        AuthenticationResult result = AuthenticationResult.success(null);

        // When/Then
        assertThat(result.equals(result)).isTrue();
    }

    @Test
    void shouldTestEqualsWithEqualObjects() {
        // Given
        AuthResponse authResponse = AuthResponse.builder().token("token").build();
        AuthenticationResult result1 = AuthenticationResult.builder()
                .success(true)
                .message("message")
                .authResponse(authResponse)
                .requiresEmailVerification(false)
                .requiresAdditionalSetup(false)
                .build();
        AuthenticationResult result2 = AuthenticationResult.builder()
                .success(true)
                .message("message")
                .authResponse(authResponse)
                .requiresEmailVerification(false)
                .requiresAdditionalSetup(false)
                .build();

        // When/Then
        assertThat(result1.equals(result2)).isTrue();
        assertThat(result1.hashCode()).isEqualTo(result2.hashCode());
    }

    @Test
    void shouldTestNotEqualsWithDifferentSuccess() {
        // Given
        AuthenticationResult result1 = AuthenticationResult.builder().success(true).build();
        AuthenticationResult result2 = AuthenticationResult.builder().success(false).build();

        // When/Then
        assertThat(result1.equals(result2)).isFalse();
    }

    @Test
    void shouldTestNotEqualsWithDifferentMessage() {
        // Given
        AuthenticationResult result1 = AuthenticationResult.builder().message("msg1").build();
        AuthenticationResult result2 = AuthenticationResult.builder().message("msg2").build();

        // When/Then
        assertThat(result1.equals(result2)).isFalse();
    }

    @Test
    void shouldTestNotEqualsWithDifferentAuthResponse() {
        // Given
        AuthResponse authResponse1 = AuthResponse.builder().token("token1").build();
        AuthResponse authResponse2 = AuthResponse.builder().token("token2").build();
        AuthenticationResult result1 = AuthenticationResult.builder().authResponse(authResponse1).build();
        AuthenticationResult result2 = AuthenticationResult.builder().authResponse(authResponse2).build();

        // When/Then
        assertThat(result1.equals(result2)).isFalse();
    }

    @Test
    void shouldTestNotEqualsWithDifferentRequiresVerification() {
        // Given
        AuthenticationResult result1 = AuthenticationResult.builder().requiresEmailVerification(true).build();
        AuthenticationResult result2 = AuthenticationResult.builder().requiresEmailVerification(false).build();

        // When/Then
        assertThat(result1.equals(result2)).isFalse();
    }

    @Test
    void shouldTestNotEqualsWithDifferentRequiresSetup() {
        // Given
        AuthenticationResult result1 = AuthenticationResult.builder().requiresAdditionalSetup(true).build();
        AuthenticationResult result2 = AuthenticationResult.builder().requiresAdditionalSetup(false).build();

        // When/Then
        assertThat(result1.equals(result2)).isFalse();
    }

    @Test
    void shouldTestEqualsWithNull() {
        // Given
        AuthenticationResult result = AuthenticationResult.success(null);

        // When/Then
        assertThat(result.equals(null)).isFalse();
    }

    @Test
    void shouldTestEqualsWithDifferentClass() {
        // Given
        AuthenticationResult result = AuthenticationResult.success(null);

        // When/Then
        assertThat(result.equals("different class")).isFalse();
    }

    @Test
    void shouldTestHashCodeConsistency() {
        // Given
        AuthResponse authResponse = AuthResponse.builder().token("token").build();
        AuthenticationResult result = AuthenticationResult.builder()
                .success(true)
                .message("message")
                .authResponse(authResponse)
                .build();

        // When
        int hashCode1 = result.hashCode();
        int hashCode2 = result.hashCode();

        // Then
        assertThat(hashCode1).isEqualTo(hashCode2);
    }

    @Test
    void shouldTestToStringContainsAllFields() {
        // Given
        AuthResponse authResponse = AuthResponse.builder().token("token123").build();
        AuthenticationResult result = AuthenticationResult.builder()
                .success(true)
                .message("test message")
                .authResponse(authResponse)
                .requiresEmailVerification(true)
                .requiresAdditionalSetup(false)
                .build();

        // When
        String toString = result.toString();

        // Then
        assertThat(toString).contains("success=true");
        assertThat(toString).contains("test message");
        assertThat(toString).contains("requiresEmailVerification=true");
        assertThat(toString).contains("requiresAdditionalSetup=false");
    }

    @Test
    void shouldTestCanEqual() {
        // Given
        AuthenticationResult result1 = new AuthenticationResult();
        AuthenticationResult result2 = new AuthenticationResult();

        // When/Then - Lombok's canEqual method
        assertThat(result1.equals(result2)).isTrue();
    }

    @Test
    void shouldTestAllSetters() {
        // Given
        AuthenticationResult result = new AuthenticationResult();
        AuthResponse authResponse = AuthResponse.builder().token("new-token").build();

        // When
        result.setSuccess(true);
        result.setMessage("new message");
        result.setAuthResponse(authResponse);
        result.setRequiresEmailVerification(true);
        result.setRequiresAdditionalSetup(true);

        // Then
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getMessage()).isEqualTo("new message");
        assertThat(result.getAuthResponse()).isEqualTo(authResponse);
        assertThat(result.isRequiresEmailVerification()).isTrue();
        assertThat(result.isRequiresAdditionalSetup()).isTrue();
    }

    @Test
    void shouldTestBuilderWithNullValues() {
        // When
        AuthenticationResult result = AuthenticationResult.builder()
                .success(false)
                .message(null)
                .authResponse(null)
                .requiresEmailVerification(false)
                .requiresAdditionalSetup(false)
                .build();

        // Then
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getMessage()).isNull();
        assertThat(result.getAuthResponse()).isNull();
    }
}
