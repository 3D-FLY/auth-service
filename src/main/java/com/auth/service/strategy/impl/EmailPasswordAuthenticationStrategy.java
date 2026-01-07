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
import com.auth.service.strategy.AuthenticationStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmailPasswordAuthenticationStrategy implements AuthenticationStrategy {
    
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final EmailVerificationService emailVerificationService;
    
    @Override
    public AuthenticationType getAuthenticationType() {
        return AuthenticationType.EMAIL_PASSWORD;
    }
    
    @Override
    public boolean supportsEmailVerification() {
        return true;
    }
    
    @Override
    public AuthenticationResult register(RegisterRequest request) {
        log.info("Email/Password registration attempt for: {}", request.getEmail());
        
        // Validate password confirmation
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new PasswordMismatchException("Passwords do not match");
        }
        
        // Check if user already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException("Email is already registered");
        }
        
        // Create new user (disabled until email verification)
        var user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .enabled(false) // Disabled until email verification
                .accountNonExpired(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .emailVerified(false)
                .createdAt(LocalDateTime.now())
                .build();
        
        userRepository.save(user);
        
        // Send verification email
        emailVerificationService.sendVerificationCode(request.getEmail(), request.getFirstName());
        
        log.info("Email/Password user registered successfully: {}", request.getEmail());
        
        return AuthenticationResult.requiresVerification(
                "Registration successful. Please check your email for verification code."
        );
    }
    
    @Override
    public AuthResponse login(LoginRequest request) {
        log.info("Email/Password login attempt for: {}", request.getEmail());
        
        try {
            // Authenticate user
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getPassword()
                    )
            );
            
            // Get user and generate token
            var user = userRepository.findByEmail(request.getEmail())
                    .orElseThrow(() -> new InvalidCredentialsException("Invalid credentials"));
            
            // Update last login time
            user.setLastLoginAt(LocalDateTime.now());
            userRepository.save(user);
            
            var jwtToken = jwtService.generateToken(user);
            
            log.info("Email/Password user logged in successfully: {}", request.getEmail());
            
            return buildAuthResponse(user, jwtToken);
            
        } catch (BadCredentialsException e) {
            log.warn("Failed Email/Password login attempt for: {}", request.getEmail());
            throw new InvalidCredentialsException("Invalid email or password");
        }
    }
    
    private AuthResponse buildAuthResponse(User user, String token) {
        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(jwtService.getExpirationTime() / 1000)
                .user(AuthResponse.UserInfo.builder()
                        .id(user.getId())
                        .email(user.getEmail())
                        .firstName(user.getFirstName())
                        .lastName(user.getLastName())
                        .fullName(user.getFullName())
                        .role(user.getRole().name())
                        .createdAt(user.getCreatedAt())
                        .lastLoginAt(user.getLastLoginAt())
                        .build())
                .build();
    }
}
