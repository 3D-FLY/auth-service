package com.auth.service.strategy;

import com.auth.service.dto.AuthResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result of authentication operations that can contain either
 * a success response with JWT token or a message requiring further action
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthenticationResult {
    
    private boolean success;
    private String message;
    private AuthResponse authResponse;
    private boolean requiresEmailVerification;
    private boolean requiresAdditionalSetup;
    
    // Factory methods for common results
    public static AuthenticationResult success(AuthResponse authResponse) {
        return AuthenticationResult.builder()
                .success(true)
                .authResponse(authResponse)
                .requiresEmailVerification(false)
                .requiresAdditionalSetup(false)
                .build();
    }
    
    public static AuthenticationResult requiresVerification(String message) {
        return AuthenticationResult.builder()
                .success(false)
                .message(message)
                .requiresEmailVerification(true)
                .requiresAdditionalSetup(false)
                .build();
    }
    
    public static AuthenticationResult requiresSetup(String message) {
        return AuthenticationResult.builder()
                .success(false)
                .message(message)
                .requiresEmailVerification(false)
                .requiresAdditionalSetup(true)
                .build();
    }
    
    public static AuthenticationResult failure(String message) {
        return AuthenticationResult.builder()
                .success(false)
                .message(message)
                .requiresEmailVerification(false)
                .requiresAdditionalSetup(false)
                .build();
    }
}
