package com.auth.service.factory;

import com.auth.service.enums.AuthenticationType;
import com.auth.service.strategy.AuthenticationStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class AuthenticationStrategyFactory {
    
    private final Map<AuthenticationType, AuthenticationStrategy> strategies = new HashMap<>();
    
    @Autowired
    public AuthenticationStrategyFactory(List<AuthenticationStrategy> authenticationStrategies) {
        for (AuthenticationStrategy strategy : authenticationStrategies) {
            strategies.put(strategy.getAuthenticationType(), strategy);
            log.info("Registered authentication strategy: {} -> {}", 
                    strategy.getAuthenticationType(), 
                    strategy.getClass().getSimpleName());
        }
    }
    
    /**
     * Get authentication strategy for the given type
     */
    public AuthenticationStrategy getStrategy(AuthenticationType type) {
        AuthenticationStrategy strategy = strategies.get(type);
        if (strategy == null) {
            throw new IllegalArgumentException("No authentication strategy found for type: " + type);
        }
        return strategy;
    }
    
    /**
     * Get authentication strategy by code
     */
    public AuthenticationStrategy getStrategy(String code) {
        AuthenticationType type = AuthenticationType.fromCode(code);
        return getStrategy(type);
    }
    
    /**
     * Check if authentication type is supported
     */
    public boolean isSupported(AuthenticationType type) {
        return strategies.containsKey(type);
    }
    
    /**
     * Get all available authentication types
     */
    public Map<AuthenticationType, AuthenticationStrategy> getAllStrategies() {
        return new HashMap<>(strategies);
    }
    
    /**
     * Get available authentication types with their status
     */
    public Map<AuthenticationType, AuthenticationInfo> getAvailableAuthTypes() {
        Map<AuthenticationType, AuthenticationInfo> result = new HashMap<>();
        
        for (Map.Entry<AuthenticationType, AuthenticationStrategy> entry : strategies.entrySet()) {
            AuthenticationStrategy strategy = entry.getValue();
            AuthenticationInfo info = AuthenticationInfo.builder()
                    .type(entry.getKey())
                    .displayName(strategy.getDisplayName())
                    .supportsEmailVerification(strategy.supportsEmailVerification())
                    .requiresAdditionalSetup(strategy.requiresAdditionalSetup())
                    .available(!strategy.requiresAdditionalSetup())
                    .build();
            result.put(entry.getKey(), info);
        }
        
        return result;
    }
    
    @lombok.Data
    @lombok.Builder
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class AuthenticationInfo {
        private AuthenticationType type;
        private String displayName;
        private boolean supportsEmailVerification;
        private boolean requiresAdditionalSetup;
        private boolean available;
    }
}
