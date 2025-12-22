package com.auth.service.controller;

import com.auth.service.dto.*;
import com.auth.service.enums.AuthenticationType;
import com.auth.service.factory.AuthenticationStrategyFactory;
import com.auth.service.service.MultiAuthService;
import com.auth.service.strategy.AuthenticationResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class AuthController {
    
    private final MultiAuthService authService;
    
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        log.info("Registration request received for email: {} with auth type: {}", 
                request.getEmail(), request.getAuthenticationType());
        
        AuthenticationResult result = authService.register(request);
        
        if (result.isSuccess()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(result.getAuthResponse());
        } else {
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", result.getMessage()));
        }
    }
    
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("Login request received for email: {} with auth type: {}", 
                request.getEmail(), request.getAuthenticationType());
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/google")
    public ResponseEntity<AuthResponse> googleAuth(@Valid @RequestBody GoogleAuthRequest request) {
        log.info("Google authentication request received");
        AuthResponse response = authService.loginWithGoogle(request);
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/verify-email")
    public ResponseEntity<AuthResponse> verifyEmail(@Valid @RequestBody EmailVerificationRequest request) {
        log.info("Email verification request received for email: {}", request.getEmail());
        AuthResponse response = authService.verifyEmail(request);
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/resend-verification")
    public ResponseEntity<Map<String, String>> resendVerificationCode(@Valid @RequestBody ResendVerificationRequest request) {
        log.info("Resend verification code request received for email: {}", request.getEmail());
        String message = authService.resendVerificationCode(request);
        return ResponseEntity.ok(Map.of("message", message));
    }
    
    @GetMapping("/types")
    public ResponseEntity<Map<AuthenticationType, AuthenticationStrategyFactory.AuthenticationInfo>> getAuthTypes() {
        Map<AuthenticationType, AuthenticationStrategyFactory.AuthenticationInfo> authTypes = 
                authService.getAvailableAuthTypes();
        return ResponseEntity.ok(authTypes);
    }
    
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Multi-Authentication service is running");
    }
}
