package com.auth.service.service;

import com.auth.service.dto.*;
import com.auth.service.entity.User;
import com.auth.service.enums.AuthenticationType;
import com.auth.service.exception.InvalidCredentialsException;
import com.auth.service.factory.AuthenticationStrategyFactory;
import com.auth.service.repository.UserRepository;
import com.auth.service.strategy.AuthenticationResult;
import com.auth.service.strategy.AuthenticationStrategy;
import com.auth.service.strategy.impl.GoogleAuthenticationStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class MultiAuthService {
    
    private final AuthenticationStrategyFactory strategyFactory;
    private final EmailVerificationService emailVerificationService;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    
    public AuthenticationResult register(RegisterRequest request) {
        log.info("Registration attempt with auth type: {} for email: {}", 
                request.getAuthenticationType(), request.getEmail());
        
        AuthenticationStrategy strategy = strategyFactory.getStrategy(request.getAuthenticationType());
        return strategy.register(request);
    }
    
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt with auth type: {} for email: {}", 
                request.getAuthenticationType(), request.getEmail());
        
        AuthenticationStrategy strategy = strategyFactory.getStrategy(request.getAuthenticationType());
        return strategy.login(request);
    }
    
    public AuthResponse loginWithGoogle(GoogleAuthRequest request) {
        log.info("Google authentication attempt");
        
        GoogleAuthenticationStrategy googleStrategy = (GoogleAuthenticationStrategy) 
                strategyFactory.getStrategy(AuthenticationType.GOOGLE);
        
        return googleStrategy.authenticateWithGoogle(request);
    }
    
    public AuthResponse verifyEmail(EmailVerificationRequest request) {
        log.info("Email verification attempt for: {}", request.getEmail());
        
        // Email verification is independent of auth type
        emailVerificationService.verifyCode(request.getEmail(), request.getCode());
        
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        
        user.setEnabled(true);
        userRepository.save(user);
        
        String jwtToken = jwtService.generateToken(user);
        
        log.info("Email verified successfully for: {}", request.getEmail());
        
        return buildAuthResponse(user, jwtToken);
    }
    
    public String resendVerificationCode(ResendVerificationRequest request) {
        log.info("Resend verification code request for: {}", request.getEmail());
        
        emailVerificationService.resendVerificationCode(request.getEmail());
        
        log.info("Verification code resent to: {}", request.getEmail());
        
        return "Verification code sent successfully. Please check your email.";
    }
    
    public Map<AuthenticationType, AuthenticationStrategyFactory.AuthenticationInfo> getAvailableAuthTypes() {
        return strategyFactory.getAvailableAuthTypes();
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
