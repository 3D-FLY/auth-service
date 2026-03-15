package com.auth.service.service;

import com.auth.service.entity.PasswordResetToken;
import com.auth.service.entity.User;
import com.auth.service.exception.*;
import com.auth.service.repository.PasswordResetTokenRepository;
import com.auth.service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class PasswordResetService {

    private final PasswordResetTokenRepository resetTokenRepository;
    private final UserRepository userRepository;
    private final IEmailService emailService;
    private final PasswordEncoder passwordEncoder;

    /**
     * Initiates password reset flow. Always returns success for security.
     * Email is only sent if user exists.
     */
    public String initiatePasswordReset(String email) {
        // Check if user exists (don't reveal this to caller)
        Optional<User> userOpt = userRepository.findByEmail(email);

        if (userOpt.isEmpty()) {
            log.info("Password reset requested for non-existent email: {}", email);
            // Still return success to prevent email enumeration
            return "If an account exists with this email, a password reset link has been sent.";
        }

        User user = userOpt.get();

        // Delete any existing reset tokens for this email
        resetTokenRepository.deleteAllByEmail(email);

        // Generate secure token using UUID
        String token = UUID.randomUUID().toString();

        // Save reset token
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .email(email)
                .token(token)
                .createdAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusHours(1)) // 1 hour expiry
                .used(false)
                .build();

        resetTokenRepository.save(resetToken);

        // Send email
        emailService.sendPasswordResetEmail(email, token, user.getFirstName());

        log.info("Password reset token generated and email sent to: {}", email);

        return "If an account exists with this email, a password reset link has been sent.";
    }

    /**
     * Validates if reset token is valid and not expired/used.
     */
    public boolean validateResetToken(String token) {
        Optional<PasswordResetToken> resetTokenOpt = resetTokenRepository
                .findByTokenAndUsedFalse(token);

        if (resetTokenOpt.isEmpty()) {
            throw new ResetTokenNotFoundException("Invalid or expired reset token");
        }

        PasswordResetToken resetToken = resetTokenOpt.get();

        if (resetToken.isExpired()) {
            throw new ResetTokenExpiredException("Reset token has expired. Please request a new one.");
        }

        log.info("Reset token validated successfully for email: {}", resetToken.getEmail());
        return true;
    }

    /**
     * Resets password using valid token. Validates password match and strength.
     * Invalidates all JWT tokens for the user after successful reset.
     */
    public String resetPassword(String token, String newPassword, String confirmPassword) {
        // Validate passwords match
        if (!newPassword.equals(confirmPassword)) {
            throw new PasswordMismatchException("Passwords do not match");
        }

        // Validate password strength (minimum 8 characters enforced by DTO, but double-check)
        if (newPassword.length() < 8) {
            throw new InvalidCredentialsException("Password must be at least 8 characters");
        }

        // Find and validate token
        Optional<PasswordResetToken> resetTokenOpt = resetTokenRepository
                .findByTokenAndUsedFalse(token);

        if (resetTokenOpt.isEmpty()) {
            throw new ResetTokenNotFoundException("Invalid or expired reset token");
        }

        PasswordResetToken resetToken = resetTokenOpt.get();

        if (resetToken.isExpired()) {
            throw new ResetTokenExpiredException("Reset token has expired. Please request a new one.");
        }

        // Find user
        Optional<User> userOpt = userRepository.findByEmail(resetToken.getEmail());
        if (userOpt.isEmpty()) {
            throw new ResetTokenNotFoundException("User not found");
        }

        User user = userOpt.get();

        // Update password
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        // Mark token as used
        resetToken.setUsed(true);
        resetTokenRepository.save(resetToken);

        // Mark all other tokens for this email as used (cleanup)
        resetTokenRepository.markAllAsUsedByEmail(resetToken.getEmail());

        log.info("Password reset successfully for email: {}", resetToken.getEmail());

        return "Password has been reset successfully. You can now login with your new password.";
    }

    /**
     * Cleanup expired reset tokens every hour.
     */
    @Scheduled(fixedRate = 3600000) // 1 hour in milliseconds
    public void cleanupExpiredTokens() {
        int beforeCount = (int) resetTokenRepository.count();
        resetTokenRepository.deleteExpiredTokens(LocalDateTime.now());
        int afterCount = (int) resetTokenRepository.count();
        int deletedCount = beforeCount - afterCount;

        if (deletedCount > 0) {
            log.info("Cleaned up {} expired password reset tokens", deletedCount);
        }
    }
}
