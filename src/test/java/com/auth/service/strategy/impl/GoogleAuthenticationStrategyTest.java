package com.auth.service.strategy.impl;

import com.auth.service.dto.AuthResponse;
import com.auth.service.dto.GoogleAuthRequest;
import com.auth.service.dto.LoginRequest;
import com.auth.service.dto.RegisterRequest;
import com.auth.service.entity.User;
import com.auth.service.enums.AuthenticationType;
import com.auth.service.exception.InvalidCredentialsException;
import com.auth.service.repository.UserRepository;
import com.auth.service.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GoogleAuthenticationStrategyTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private GoogleAuthenticationStrategy googleAuthenticationStrategy;

    private User testUser;
    private String validGoogleResponse;
    private String googleClientId = "test-client-id.apps.googleusercontent.com";

    @BeforeEach
    void setUp() {
        // Set up google client ID
        ReflectionTestUtils.setField(googleAuthenticationStrategy, "googleClientId", googleClientId);

        // Inject mocked RestTemplate
        ReflectionTestUtils.setField(googleAuthenticationStrategy, "restTemplate", restTemplate);

        // Inject ObjectMapper
        ReflectionTestUtils.setField(googleAuthenticationStrategy, "objectMapper", new ObjectMapper());

        testUser = User.builder()
                .id(1L)
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .password("")
                .role(User.Role.SELLER)
                .enabled(true)
                .emailVerified(true)
                .accountNonExpired(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .createdAt(LocalDateTime.now())
                .build();

        // Valid Google API response
        validGoogleResponse = """
                {
                    "email": "test@example.com",
                    "email_verified": true,
                    "given_name": "Test",
                    "family_name": "User",
                    "picture": "https://example.com/photo.jpg",
                    "sub": "google-user-id-123",
                    "aud": "test-client-id.apps.googleusercontent.com"
                }
                """;
    }

    @Test
    void shouldReturnGoogleAuthenticationType() {
        // When
        AuthenticationType type = googleAuthenticationStrategy.getAuthenticationType();

        // Then
        assertThat(type).isEqualTo(AuthenticationType.GOOGLE);
    }

    @Test
    void shouldNotSupportEmailVerification() {
        // When
        boolean supports = googleAuthenticationStrategy.supportsEmailVerification();

        // Then
        assertThat(supports).isFalse();
    }

    @Test
    void shouldRequireAdditionalSetupWhenClientIdIsNull() {
        // Given
        ReflectionTestUtils.setField(googleAuthenticationStrategy, "googleClientId", null);

        // When
        boolean requiresSetup = googleAuthenticationStrategy.requiresAdditionalSetup();

        // Then
        assertThat(requiresSetup).isTrue();
    }

    @Test
    void shouldRequireAdditionalSetupWhenClientIdIsEmpty() {
        // Given
        ReflectionTestUtils.setField(googleAuthenticationStrategy, "googleClientId", "");

        // When
        boolean requiresSetup = googleAuthenticationStrategy.requiresAdditionalSetup();

        // Then
        assertThat(requiresSetup).isTrue();
    }

    @Test
    void shouldRequireAdditionalSetupWhenClientIdIsBlank() {
        // Given
        ReflectionTestUtils.setField(googleAuthenticationStrategy, "googleClientId", "   ");

        // When
        boolean requiresSetup = googleAuthenticationStrategy.requiresAdditionalSetup();

        // Then
        assertThat(requiresSetup).isTrue();
    }

    @Test
    void shouldNotRequireAdditionalSetupWhenClientIdIsValid() {
        // When
        boolean requiresSetup = googleAuthenticationStrategy.requiresAdditionalSetup();

        // Then
        assertThat(requiresSetup).isFalse();
    }

    @Test
    void shouldThrowExceptionForRegisterMethod() {
        // Given
        RegisterRequest request = RegisterRequest.builder().build();

        // When/Then
        assertThatThrownBy(() -> googleAuthenticationStrategy.register(request))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("Use Google ID token authentication instead");
    }

    @Test
    void shouldThrowExceptionForLoginMethod() {
        // Given
        LoginRequest request = LoginRequest.builder().build();

        // When/Then
        assertThatThrownBy(() -> googleAuthenticationStrategy.login(request))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("Use Google ID token authentication instead");
    }

    @Test
    void shouldAuthenticateWithGoogleForNewUser() {
        // Given
        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(validGoogleResponse);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        // When
        AuthResponse response = googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        verify(userRepository).save(userCaptor.capture());

        User createdUser = userCaptor.getValue();
        assertThat(createdUser.getEmail()).isEqualTo("test@example.com");
        assertThat(createdUser.getFirstName()).isEqualTo("Test");
        assertThat(createdUser.getLastName()).isEqualTo("User");
        assertThat(createdUser.getEnabled()).isTrue();
        assertThat(createdUser.getEmailVerified()).isTrue();
        assertThat(createdUser.getRole()).isEqualTo(User.Role.SELLER);
        assertThat(createdUser.getPassword()).isEmpty();
        assertThat(createdUser.getLastLoginAt()).isNotNull();

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresIn()).isEqualTo(1800);
        assertThat(response.getUser().getEmail()).isEqualTo("test@example.com");
    }

    @Test
    void shouldAuthenticateWithGoogleForExistingUser() {
        // Given
        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(validGoogleResponse);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        AuthResponse response = googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        verify(userRepository).save(testUser);
        assertThat(testUser.getLastLoginAt()).isNotNull();
        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUser().getEmail()).isEqualTo("test@example.com");
    }

    @Test
    void shouldUpdateExistingUserWithMissingFirstName() {
        // Given
        testUser.setFirstName(null);

        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(validGoogleResponse);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        assertThat(testUser.getFirstName()).isEqualTo("Test");
    }

    @Test
    void shouldUpdateExistingUserWithEmptyFirstName() {
        // Given
        testUser.setFirstName("");

        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(validGoogleResponse);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        assertThat(testUser.getFirstName()).isEqualTo("Test");
    }

    @Test
    void shouldUpdateExistingUserWithMissingLastName() {
        // Given
        testUser.setLastName(null);

        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(validGoogleResponse);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        assertThat(testUser.getLastName()).isEqualTo("User");
    }

    @Test
    void shouldUpdateExistingUserWithEmptyLastName() {
        // Given
        testUser.setLastName("");

        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(validGoogleResponse);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        assertThat(testUser.getLastName()).isEqualTo("User");
    }

    @Test
    void shouldEnableDisabledUserOnGoogleLogin() {
        // Given
        testUser.setEnabled(false);
        testUser.setEmailVerified(false);

        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(validGoogleResponse);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        assertThat(testUser.getEnabled()).isTrue();
        assertThat(testUser.getEmailVerified()).isTrue();
        assertThat(testUser.getEmailVerifiedAt()).isNotNull();
    }

    @Test
    void shouldThrowExceptionWhenGoogleAuthNotConfigured() {
        // Given
        ReflectionTestUtils.setField(googleAuthenticationStrategy, "googleClientId", "");
        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        // When/Then
        assertThatThrownBy(() -> googleAuthenticationStrategy.authenticateWithGoogle(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Google authentication is not configured");
    }

    @Test
    void shouldThrowExceptionWhenGoogleTokenIsInvalid() {
        // Given
        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("invalid-google-token")
                .build();

        String errorResponse = """
                {
                    "error": "invalid_token",
                    "error_description": "Invalid Value"
                }
                """;

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(errorResponse);

        // When/Then
        assertThatThrownBy(() -> googleAuthenticationStrategy.authenticateWithGoogle(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Invalid Google token");
    }

    @Test
    void shouldThrowExceptionWhenGoogleTokenAudienceMismatch() {
        // Given
        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        String wrongAudienceResponse = """
                {
                    "email": "test@example.com",
                    "email_verified": true,
                    "given_name": "Test",
                    "family_name": "User",
                    "picture": "https://example.com/photo.jpg",
                    "sub": "google-user-id-123",
                    "aud": "different-client-id.apps.googleusercontent.com"
                }
                """;

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(wrongAudienceResponse);

        // When/Then
        // Note: The inner exception message is "Google token not for this application"
        // but it's caught and rethrown as "Invalid Google token"
        assertThatThrownBy(() -> googleAuthenticationStrategy.authenticateWithGoogle(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Invalid Google token");
    }

    @Test
    void shouldThrowExceptionWhenRestTemplateThrowsException() {
        // Given
        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenThrow(new RuntimeException("Network error"));

        // When/Then
        assertThatThrownBy(() -> googleAuthenticationStrategy.authenticateWithGoogle(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Invalid Google token");
    }

    @Test
    void shouldHandleGoogleResponseWithoutPicture() {
        // Given
        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        String responseWithoutPicture = """
                {
                    "email": "test@example.com",
                    "email_verified": true,
                    "given_name": "Test",
                    "family_name": "User",
                    "sub": "google-user-id-123",
                    "aud": "test-client-id.apps.googleusercontent.com"
                }
                """;

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(responseWithoutPicture);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        AuthResponse response = googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("jwt-token");
    }

    @Test
    void shouldCallGoogleApiWithCorrectUrl() {
        // Given
        String idToken = "google-id-token-123";
        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken(idToken)
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(validGoogleResponse);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        String expectedUrl = "https://www.googleapis.com/oauth2/v3/tokeninfo?id_token=" + idToken;
        verify(restTemplate).getForObject(expectedUrl, String.class);
    }

    @Test
    void shouldBuildAuthResponseWithCorrectUserInfo() {
        // Given
        testUser.setId(42L);
        testUser.setCreatedAt(LocalDateTime.of(2025, 1, 1, 10, 0));

        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(validGoogleResponse);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        AuthResponse response = googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        assertThat(response.getUser().getId()).isEqualTo(42L);
        assertThat(response.getUser().getEmail()).isEqualTo("test@example.com");
        assertThat(response.getUser().getFirstName()).isEqualTo("Test");
        assertThat(response.getUser().getLastName()).isEqualTo("User");
        assertThat(response.getUser().getFullName()).isEqualTo("Test User");
        assertThat(response.getUser().getRole()).isEqualTo("SELLER");
        assertThat(response.getUser().getCreatedAt()).isEqualTo(LocalDateTime.of(2025, 1, 1, 10, 0));
        assertThat(response.getUser().getLastLoginAt()).isNotNull();
    }

    @Test
    void shouldThrowExceptionWhenGoogleResponseIsInvalidJson() {
        // Given
        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn("invalid json {");

        // When/Then
        assertThatThrownBy(() -> googleAuthenticationStrategy.authenticateWithGoogle(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Invalid Google token");
    }

    @Test
    void shouldNotUpdateFirstNameIfAlreadySet() {
        // Given
        testUser.setFirstName("ExistingFirst");

        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(validGoogleResponse);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        assertThat(testUser.getFirstName()).isEqualTo("ExistingFirst");
    }

    @Test
    void shouldNotUpdateLastNameIfAlreadySet() {
        // Given
        testUser.setLastName("ExistingLast");

        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(validGoogleResponse);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        assertThat(testUser.getLastName()).isEqualTo("ExistingLast");
    }

    @Test
    void shouldNotEnableUserIfAlreadyEnabled() {
        // Given
        testUser.setEnabled(true);
        testUser.setEmailVerified(true);
        LocalDateTime originalVerifiedAt = LocalDateTime.of(2024, 1, 1, 10, 0);
        testUser.setEmailVerifiedAt(originalVerifiedAt);

        GoogleAuthRequest request = GoogleAuthRequest.builder()
                .idToken("valid-google-token")
                .build();

        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn(validGoogleResponse);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        googleAuthenticationStrategy.authenticateWithGoogle(request);

        // Then
        assertThat(testUser.getEnabled()).isTrue();
        assertThat(testUser.getEmailVerifiedAt()).isEqualTo(originalVerifiedAt);
    }
}
