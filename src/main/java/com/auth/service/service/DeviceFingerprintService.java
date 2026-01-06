package com.auth.service.service;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

@Service
@Slf4j
public class DeviceFingerprintService {

    /**
     * Generates a device fingerprint from IP address and User-Agent.
     * This helps prevent token theft by binding tokens to specific devices.
     */
    public String generateFingerprint(HttpServletRequest request) {
        String ipAddress = getClientIpAddress(request);
        String userAgent = getUserAgent(request);

        String rawFingerprint = ipAddress + "|" + userAgent;

        // Hash the fingerprint for security (don't expose raw IP/UA in token)
        return hashFingerprint(rawFingerprint);
    }

    /**
     * Validates that the current request matches the fingerprint stored in the token.
     */
    public boolean validateFingerprint(String tokenFingerprint, HttpServletRequest request) {
        if (tokenFingerprint == null || tokenFingerprint.isEmpty()) {
            log.warn("Token has no fingerprint - rejecting for security");
            return false;
        }

        String currentFingerprint = generateFingerprint(request);
        boolean matches = tokenFingerprint.equals(currentFingerprint);

        if (!matches) {
            log.warn("Device fingerprint mismatch - possible token theft detected. Token FP: {}, Current FP: {}",
                    tokenFingerprint.substring(0, 8) + "...",
                    currentFingerprint.substring(0, 8) + "...");
        }

        return matches;
    }

    /**
     * Extracts client IP address, accounting for proxies and load balancers.
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String[] headerNames = {
            "X-Forwarded-For",
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP",
            "HTTP_X_FORWARDED_FOR",
            "HTTP_X_FORWARDED",
            "HTTP_X_CLUSTER_CLIENT_IP",
            "HTTP_CLIENT_IP",
            "HTTP_FORWARDED_FOR",
            "HTTP_FORWARDED",
            "HTTP_VIA",
            "REMOTE_ADDR"
        };

        for (String header : headerNames) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // X-Forwarded-For can contain multiple IPs, take the first one
                if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        }

        String remoteAddr = request.getRemoteAddr();
        return remoteAddr != null ? remoteAddr : "unknown";
    }

    /**
     * Extracts User-Agent header.
     */
    private String getUserAgent(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        return userAgent != null ? userAgent : "unknown";
    }

    /**
     * Hashes the fingerprint using SHA-256 for security.
     */
    private String hashFingerprint(String fingerprint) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(fingerprint.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            log.error("SHA-256 algorithm not found", e);
            // Fallback to simple encoding (not ideal, but prevents crash)
            return Base64.getEncoder().encodeToString(fingerprint.getBytes(StandardCharsets.UTF_8));
        }
    }
}
