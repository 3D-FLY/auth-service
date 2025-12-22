package com.auth.service.strategy;

import com.auth.service.dto.AuthResponse;
import com.auth.service.dto.LoginRequest;
import com.auth.service.dto.RegisterRequest;
import com.auth.service.enums.AuthenticationType;

/**
 * Strategy interface for different authentication methods
 */
public interface AuthenticationStrategy {
    
    /**
     * Get the authentication type this strategy handles
     */
    AuthenticationType getAuthenticationType();
    
    /**
     * Register a new user using this authentication method
     * 
     * @param request Registration request containing user details
     * @return Registration response (may contain message or auth response)
     */
    AuthenticationResult register(RegisterRequest request);
    
    /**
     * Login a user using this authentication method
     * 
     * @param request Login request containing credentials
     * @return Authentication response with JWT token and user details
     */
    AuthResponse login(LoginRequest request);
    
    /**
     * Check if this authentication method supports email verification
     */
    default boolean supportsEmailVerification() {
        return false;
    }
    
    /**
     * Check if this authentication method requires additional setup
     */
    default boolean requiresAdditionalSetup() {
        return false;
    }
    
    /**
     * Get the display name for this authentication method
     */
    default String getDisplayName() {
        return getAuthenticationType().getDescription();
    }
}
