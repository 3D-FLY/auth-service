package com.auth.service.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory token blacklist service for logout functionality.
 *
 * NOTE: This is an in-memory implementation suitable for single-instance deployments.
 * For production with multiple instances, consider using Redis or a distributed cache.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class TokenBlacklistService {

    private final JwtService jwtService;

    // Map of token hash -> expiration date
    private final ConcurrentHashMap<String, Date> blacklistedTokens = new ConcurrentHashMap<>();

    /**
     * Adds a token to the blacklist (logout).
     */
    public void blacklistToken(String token) {
        try {
            Date expiration = jwtService.extractClaim(token, claims -> claims.getExpiration());
            String tokenHash = hashToken(token);
            blacklistedTokens.put(tokenHash, expiration);
            log.info("Token blacklisted successfully. Total blacklisted: {}", blacklistedTokens.size());
        } catch (Exception e) {
            log.error("Failed to blacklist token: {}", e.getMessage());
        }
    }

    /**
     * Checks if a token is blacklisted.
     */
    public boolean isBlacklisted(String token) {
        String tokenHash = hashToken(token);
        return blacklistedTokens.containsKey(tokenHash);
    }

    /**
     * Cleans up expired tokens from blacklist every hour.
     * This prevents memory leaks by removing tokens that have already expired.
     */
    @Scheduled(fixedRate = 3600000) // Run every hour
    public void cleanupExpiredTokens() {
        Date now = new Date();
        int initialSize = blacklistedTokens.size();

        blacklistedTokens.entrySet().removeIf(entry -> entry.getValue().before(now));

        int removed = initialSize - blacklistedTokens.size();
        if (removed > 0) {
            log.info("Cleaned up {} expired tokens from blacklist. Remaining: {}", removed, blacklistedTokens.size());
        }
    }

    /**
     * Gets current blacklist size (for monitoring).
     */
    public int getBlacklistSize() {
        return blacklistedTokens.size();
    }

    /**
     * Creates a hash of the token for storage (saves memory, adds security).
     */
    private String hashToken(String token) {
        // Use the token's signature part as the hash (it's unique per token)
        // JWT format: header.payload.signature
        String[] parts = token.split("\\.");
        return parts.length == 3 ? parts[2] : String.valueOf(token.hashCode());
    }
}
