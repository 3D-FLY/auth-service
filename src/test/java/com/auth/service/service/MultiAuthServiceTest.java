package com.auth.service.service;

import com.auth.service.dto.*;
import com.auth.service.entity.User;
import com.auth.service.enums.AuthenticationType;
import com.auth.service.factory.AuthenticationStrategyFactory;
import com.auth.service.repository.UserRepository;
import com.auth.service.strategy.AuthenticationResult;
import com.auth.service.strategy.AuthenticationStrategy;
import com.auth.service.strategy.impl.GoogleAuthenticationStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MultiAuthServiceTest {

    @Mock
    private AuthenticationStrategyFactory strategyFactory;

    @Mock
    private EmailVerificationService emailVerificationService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationStrategy authenticationStrategy;

    @InjectMocks
    private MultiAuthService multiAuthService;

    private User testUser;
    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .password("encodedPassword")
                .role(User.Role.SELLER)
                .emailVerified(true)
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .lastLoginAt(LocalDateTime.now())
                .build();

        registerRequest = RegisterRequest.builder()
                .email("test@example.com")
                .password("Password123")
                .confirmPassword("Password123")
                .firstName("Test")
                .lastName("User")
                .role(User.Role.SELLER)
                .authenticationType(AuthenticationType.EMAIL_PASSWORD)
                .build();

        loginRequest = LoginRequest.builder()
                .email("test@example.com")
                .password("Password123")
                .authenticationType(AuthenticationType.EMAIL_PASSWORD)
                .build();
    }

    @Test
    void shouldRegisterUser() {
        // Given
        AuthenticationResult expectedResult = AuthenticationResult.builder()
                .success(false)
                .message("Verification email sent")
                .build();

        when(strategyFactory.getStrategy(AuthenticationType.EMAIL_PASSWORD))
                .thenReturn(authenticationStrategy);
        when(authenticationStrategy.register(registerRequest))
                .thenReturn(expectedResult);

        // When
        AuthenticationResult result = multiAuthService.register(registerRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getMessage()).isEqualTo("Verification email sent");
        verify(strategyFactory).getStrategy(AuthenticationType.EMAIL_PASSWORD);
        verify(authenticationStrategy).register(registerRequest);
    }

    @Test
    void shouldLoginUser() {
        // Given
        AuthResponse expectedResponse = AuthResponse.builder()
                .token("jwt-token")
                .user(AuthResponse.UserInfo.builder().email("test@example.com").build())
                .build();

        when(strategyFactory.getStrategy(AuthenticationType.EMAIL_PASSWORD))
                .thenReturn(authenticationStrategy);
        when(authenticationStrategy.login(loginRequest))
                .thenReturn(expectedResponse);

        // When
        AuthResponse result = multiAuthService.login(loginRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getToken()).isEqualTo("jwt-token");
        verify(authenticationStrategy).login(loginRequest);
    }

    @Test
    void shouldLoginWithGoogle() {
        // Given
        GoogleAuthRequest googleRequest = GoogleAuthRequest.builder()
                .idToken("google-token")
                .build();

        AuthResponse expectedResponse = AuthResponse.builder()
                .token("jwt-token")
                .build();

        GoogleAuthenticationStrategy googleStrategy = mock(GoogleAuthenticationStrategy.class);
        when(strategyFactory.getStrategy(AuthenticationType.GOOGLE))
                .thenReturn(googleStrategy);
        when(googleStrategy.authenticateWithGoogle(googleRequest))
                .thenReturn(expectedResponse);

        // When
        AuthResponse result = multiAuthService.loginWithGoogle(googleRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getToken()).isEqualTo("jwt-token");
    }

    @Test
    void shouldVerifyEmail() {
        // Given
        EmailVerificationRequest verifyRequest = EmailVerificationRequest.builder()
                .email("test@example.com")
                .code("123456")
                .build();

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(testUser));
        when(emailVerificationService.verifyCode("test@example.com", "123456"))
                .thenReturn(true);
        when(jwtService.generateToken(any())).thenReturn("jwt-token");

        // When
        AuthResponse result = multiAuthService.verifyEmail(verifyRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getToken()).isEqualTo("jwt-token");
        assertThat(result.getUser().getEmail()).isEqualTo("test@example.com");
        verify(emailVerificationService).verifyCode("test@example.com", "123456");
    }

    @Test
    void shouldThrowExceptionWhenUserNotFoundDuringVerification() {
        // Given
        EmailVerificationRequest verifyRequest = EmailVerificationRequest.builder()
                .email("nonexistent@example.com")
                .code("123456")
                .build();

        when(userRepository.findByEmail("nonexistent@example.com"))
                .thenReturn(Optional.empty());
        when(emailVerificationService.verifyCode("nonexistent@example.com", "123456"))
                .thenReturn(true);

        // When/Then
        assertThatThrownBy(() -> multiAuthService.verifyEmail(verifyRequest))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("User not found");
    }

    @Test
    void shouldResendVerificationCode() {
        // Given
        ResendVerificationRequest resendRequest = ResendVerificationRequest.builder()
                .email("test@example.com")
                .build();

        // When
        String result = multiAuthService.resendVerificationCode(resendRequest);

        // Then
        assertThat(result).contains("Verification code sent");
        verify(emailVerificationService).resendVerificationCode("test@example.com");
    }

    @Test
    void shouldGetAvailableAuthTypes() {
        // Given
        Map<AuthenticationType, AuthenticationStrategyFactory.AuthenticationInfo> expectedTypes = new HashMap<>();
        expectedTypes.put(AuthenticationType.EMAIL_PASSWORD,
                AuthenticationStrategyFactory.AuthenticationInfo.builder()
                        .type(AuthenticationType.EMAIL_PASSWORD)
                        .displayName("Email/Password")
                        .supportsEmailVerification(true)
                        .requiresAdditionalSetup(false)
                        .available(true)
                        .build());

        when(strategyFactory.getAvailableAuthTypes()).thenReturn(expectedTypes);

        // When
        Map<AuthenticationType, AuthenticationStrategyFactory.AuthenticationInfo> result =
                multiAuthService.getAvailableAuthTypes();

        // Then
        assertThat(result).isNotEmpty();
        assertThat(result).containsKey(AuthenticationType.EMAIL_PASSWORD);
    }

}
