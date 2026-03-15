package com.auth.service.strategy.impl;

import com.auth.service.dto.AuthResponse;
import com.auth.service.dto.LoginRequest;
import com.auth.service.dto.RegisterRequest;
import com.auth.service.entity.User;
import com.auth.service.enums.AuthenticationType;
import com.auth.service.exception.EmailAlreadyExistsException;
import com.auth.service.exception.InvalidCredentialsException;
import com.auth.service.exception.PasswordMismatchException;
import com.auth.service.repository.UserRepository;
import com.auth.service.service.EmailVerificationService;
import com.auth.service.service.JwtService;
import com.auth.service.strategy.AuthenticationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailPasswordAuthenticationStrategyTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private EmailVerificationService emailVerificationService;

    @InjectMocks
    private EmailPasswordAuthenticationStrategy authenticationStrategy;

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
                .enabled(true)
                .emailVerified(true)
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
    void shouldReturnCorrectAuthenticationType() {
        // When
        AuthenticationType type = authenticationStrategy.getAuthenticationType();

        // Then
        assertThat(type).isEqualTo(AuthenticationType.EMAIL_PASSWORD);
    }

    @Test
    void shouldSupportEmailVerification() {
        // When
        boolean supports = authenticationStrategy.supportsEmailVerification();

        // Then
        assertThat(supports).isTrue();
    }

    @Test
    void shouldRegisterNewUser() {
        // Given
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("encodedPassword");
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        // When
        AuthenticationResult result = authenticationStrategy.register(registerRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getMessage()).contains("Registration successful");

        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getEmail()).isEqualTo("test@example.com");
        assertThat(savedUser.getFirstName()).isEqualTo("Test");
        assertThat(savedUser.getLastName()).isEqualTo("User");
        assertThat(savedUser.getPassword()).isEqualTo("encodedPassword");
        assertThat(savedUser.getEnabled()).isFalse(); // Disabled until verification
        assertThat(savedUser.getEmailVerified()).isFalse();

        verify(emailVerificationService).sendVerificationCode("test@example.com", "Test");
    }

    @Test
    void shouldThrowExceptionWhenPasswordsDoNotMatch() {
        // Given
        registerRequest.setConfirmPassword("DifferentPassword");

        // When/Then
        assertThatThrownBy(() -> authenticationStrategy.register(registerRequest))
                .isInstanceOf(PasswordMismatchException.class)
                .hasMessageContaining("Passwords do not match");

        verify(userRepository, never()).save(any());
        verify(emailVerificationService, never()).sendVerificationCode(anyString(), anyString());
    }

    @Test
    void shouldThrowExceptionWhenEmailAlreadyExists() {
        // Given
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        // When/Then
        assertThatThrownBy(() -> authenticationStrategy.register(registerRequest))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessageContaining("Email is already registered");

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldLoginSuccessfully() {
        // Given
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(testUser)).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        AuthResponse response = authenticationStrategy.login(loginRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getUser().getEmail()).isEqualTo("test@example.com");

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(userRepository).save(testUser);
        assertThat(testUser.getLastLoginAt()).isNotNull();
    }

    @Test
    void shouldThrowExceptionForInvalidCredentials() {
        // Given
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        // When/Then
        assertThatThrownBy(() -> authenticationStrategy.login(loginRequest))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Invalid email or password");

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldThrowExceptionWhenUserNotFoundAfterAuthentication() {
        // Given
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> authenticationStrategy.login(loginRequest))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessageContaining("Invalid credentials");
    }

    @Test
    void shouldUpdateLastLoginTimeOnSuccessfulLogin() {
        // Given
        LocalDateTime beforeLogin = LocalDateTime.now();
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(testUser)).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        // When
        authenticationStrategy.login(loginRequest);

        // Then
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getLastLoginAt()).isAfter(beforeLogin.minusSeconds(1));
    }

    @Test
    void shouldEncodePasswordDuringRegistration() {
        // Given
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("encoded-password-hash");

        // When
        authenticationStrategy.register(registerRequest);

        // Then
        verify(passwordEncoder).encode("Password123");
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getPassword()).isEqualTo("encoded-password-hash");
    }

    @Test
    void shouldSetUserAsDisabledDuringRegistration() {
        // Given
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        // When
        authenticationStrategy.register(registerRequest);

        // Then
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getEnabled()).isFalse();
        assertThat(savedUser.getEmailVerified()).isFalse();
        assertThat(savedUser.getAccountNonExpired()).isTrue();
        assertThat(savedUser.getAccountNonLocked()).isTrue();
        assertThat(savedUser.getCredentialsNonExpired()).isTrue();
    }

    @Test
    void shouldBuildAuthResponseWithAllUserDetails() {
        // Given
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(testUser)).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);

        // When
        AuthResponse response = authenticationStrategy.login(loginRequest);

        // Then
        assertThat(response.getUser()).isNotNull();
        assertThat(response.getUser().getId()).isEqualTo(1L);
        assertThat(response.getUser().getEmail()).isEqualTo("test@example.com");
        assertThat(response.getUser().getFirstName()).isEqualTo("Test");
        assertThat(response.getUser().getLastName()).isEqualTo("User");
        assertThat(response.getUser().getFullName()).isEqualTo("Test User");
        assertThat(response.getUser().getRole()).isEqualTo("SELLER");
        assertThat(response.getUser().getCreatedAt()).isNotNull();
        assertThat(response.getUser().getLastLoginAt()).isNotNull();
    }

    @Test
    void shouldIncludeExpirationTimeInAuthResponse() {
        // Given
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(testUser)).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(3600000L); // 1 hour in ms

        // When
        AuthResponse response = authenticationStrategy.login(loginRequest);

        // Then
        assertThat(response.getExpiresIn()).isEqualTo(3600); // seconds
    }

    @Test
    void shouldAuthenticateWithCorrectCredentials() {
        // Given
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(any())).thenReturn("token");
        when(jwtService.getExpirationTime()).thenReturn(1800000L);
        ArgumentCaptor<UsernamePasswordAuthenticationToken> authCaptor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);

        // When
        authenticationStrategy.login(loginRequest);

        // Then
        verify(authenticationManager).authenticate(authCaptor.capture());
        UsernamePasswordAuthenticationToken authToken = authCaptor.getValue();
        assertThat(authToken.getPrincipal()).isEqualTo("test@example.com");
        assertThat(authToken.getCredentials()).isEqualTo("Password123");
    }

    @Test
    void shouldSetCreatedAtTimeDuringRegistration() {
        // Given
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        LocalDateTime before = LocalDateTime.now();

        // When
        authenticationStrategy.register(registerRequest);

        // Then
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getCreatedAt()).isNotNull();
        assertThat(savedUser.getCreatedAt()).isAfter(before.minusSeconds(1));
    }

    @Test
    void shouldSaveUserRoleDuringRegistration() {
        // Given
        registerRequest.setRole(User.Role.SUPPLIER);
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        // When
        authenticationStrategy.register(registerRequest);

        // Then
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getRole()).isEqualTo(User.Role.SUPPLIER);
    }

    @Test
    void shouldReturnAuthenticationResultRequiringVerification() {
        // Given
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");

        // When
        AuthenticationResult result = authenticationStrategy.register(registerRequest);

        // Then
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getAuthResponse()).isNull();
        assertThat(result.getMessage()).isNotNull();
    }
}
