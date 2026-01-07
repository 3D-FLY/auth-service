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
import com.auth.service.strategy.AuthenticationResult;
import com.auth.service.strategy.AuthenticationStrategy;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class GoogleAuthenticationStrategy implements AuthenticationStrategy {
    
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Value("${app.google.client-id:}")
    private String googleClientId;
    
    private static final String GOOGLE_TOKEN_INFO_URL = "https://www.googleapis.com/oauth2/v3/tokeninfo";
    
    @Override
    public AuthenticationType getAuthenticationType() {
        return AuthenticationType.GOOGLE;
    }
    
    @Override
    public boolean supportsEmailVerification() {
        return false; // Google handles email verification
    }
    
    @Override
    public boolean requiresAdditionalSetup() {
        return googleClientId == null || googleClientId.trim().isEmpty();
    }
    
    @Override
    public AuthenticationResult register(RegisterRequest request) {
        // For Google auth, registration and login are the same process
        // We don't use the standard RegisterRequest for Google
        throw new UnsupportedOperationException("Use Google ID token authentication instead");
    }
    
    @Override
    public AuthResponse login(LoginRequest request) {
        // For Google auth, we expect a special request type
        throw new UnsupportedOperationException("Use Google ID token authentication instead");
    }
    
    /**
     * Authenticate user with Google ID token
     */
    public AuthResponse authenticateWithGoogle(GoogleAuthRequest request) {
        log.info("Google authentication attempt for token");
        
        if (requiresAdditionalSetup()) {
            throw new InvalidCredentialsException("Google authentication is not configured");
        }
        
        try {
            // Verify Google ID token
            GoogleUserInfo googleUser = verifyGoogleToken(request.getIdToken());
            
            // Find or create user
            User user = findOrCreateGoogleUser(googleUser);
            
            // Update last login
            user.setLastLoginAt(LocalDateTime.now());
            userRepository.save(user);
            
            // Generate JWT token
            String jwtToken = jwtService.generateToken(user);
            
            log.info("Google user authenticated successfully: {}", googleUser.getEmail());
            
            return buildAuthResponse(user, jwtToken);
            
        } catch (Exception e) {
            log.error("Google authentication failed", e);
            throw new InvalidCredentialsException("Invalid Google token");
        }
    }
    
    private GoogleUserInfo verifyGoogleToken(String idToken) {
        try {
            String url = GOOGLE_TOKEN_INFO_URL + "?id_token=" + idToken;
            String response = restTemplate.getForObject(url, String.class);
            
            JsonNode jsonNode = objectMapper.readTree(response);
            
            // Check if token is valid and for our app
            if (jsonNode.has("error")) {
                throw new InvalidCredentialsException("Invalid Google token");
            }
            
            if (!googleClientId.equals(jsonNode.get("aud").asText())) {
                throw new InvalidCredentialsException("Google token not for this application");
            }
            
            return GoogleUserInfo.builder()
                    .email(jsonNode.get("email").asText())
                    .firstName(jsonNode.get("given_name").asText())
                    .lastName(jsonNode.get("family_name").asText())
                    .picture(jsonNode.has("picture") ? jsonNode.get("picture").asText() : null)
                    .googleId(jsonNode.get("sub").asText())
                    .emailVerified(jsonNode.get("email_verified").asBoolean())
                    .build();
                    
        } catch (Exception e) {
            log.error("Failed to verify Google token", e);
            throw new InvalidCredentialsException("Failed to verify Google token");
        }
    }
    
    private User findOrCreateGoogleUser(GoogleUserInfo googleUser) {
        Optional<User> existingUser = userRepository.findByEmail(googleUser.getEmail());
        
        if (existingUser.isPresent()) {
            // Update existing user with Google info if needed
            User user = existingUser.get();
            if (user.getFirstName() == null || user.getFirstName().isEmpty()) {
                user.setFirstName(googleUser.getFirstName());
            }
            if (user.getLastName() == null || user.getLastName().isEmpty()) {
                user.setLastName(googleUser.getLastName());
            }
            // Enable account if it was disabled
            if (!user.getEnabled()) {
                user.setEnabled(true);
                user.setEmailVerified(true);
                user.setEmailVerifiedAt(LocalDateTime.now());
            }
            return user;
        } else {
            // Create new user from Google info
            return User.builder()
                    .firstName(googleUser.getFirstName())
                    .lastName(googleUser.getLastName())
                    .email(googleUser.getEmail())
                    .password("") // No password for Google users
                    .role(User.Role.SELLER) // Default to SELLER for Google sign-ups
                    .enabled(true) // Google users are immediately enabled
                    .accountNonExpired(true)
                    .accountNonLocked(true)
                    .credentialsNonExpired(true)
                    .emailVerified(true) // Google handles email verification
                    .emailVerifiedAt(LocalDateTime.now())
                    .createdAt(LocalDateTime.now())
                    .build();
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
    
    @lombok.Data
    @lombok.Builder
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    private static class GoogleUserInfo {
        private String email;
        private String firstName;
        private String lastName;
        private String picture;
        private String googleId;
        private boolean emailVerified;
    }
}
