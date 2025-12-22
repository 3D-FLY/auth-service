package com.auth.service.service;

import com.auth.service.entity.EmailVerification;
import com.auth.service.entity.User;
import com.auth.service.exception.InvalidVerificationCodeException;
import com.auth.service.exception.VerificationCodeExpiredException;
import com.auth.service.exception.VerificationCodeNotFoundException;
import com.auth.service.repository.EmailVerificationRepository;
import com.auth.service.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class EmailVerificationService {
    
    private final EmailVerificationRepository verificationRepository;
    private final UserRepository userRepository;
    private final IEmailService emailService;
    private final SecureRandom secureRandom = new SecureRandom();
    
    public void sendVerificationCode(String email, String firstName) {
        // Delete any existing verification codes for this email
        verificationRepository.deleteAllByEmail(email);
        
        // Generate a new 6-digit code
        String code = generateVerificationCode();
        
        // Save verification code
        EmailVerification verification = EmailVerification.builder()
                .email(email)
                .code(code)
                .createdAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusMinutes(15)) // 15 minutes expiry
                .verified(false)
                .attempts(0)
                .build();
        
        verificationRepository.save(verification);
        
        // Send email
        emailService.sendVerificationEmail(email, code, firstName);
        
        log.info("Verification code sent to email: {}", email);
    }
    
    public void resendVerificationCode(String email) {
        // Check if user exists
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            throw new VerificationCodeNotFoundException("User not found");
        }
        
        User user = userOpt.get();
        
        // Check if user is already verified
        if (user.getEmailVerified()) {
            throw new InvalidVerificationCodeException("Email is already verified");
        }
        
        // Send new verification code
        sendVerificationCode(email, user.getFirstName());
    }
    
    public boolean verifyCode(String email, String code) {
        Optional<EmailVerification> verificationOpt = verificationRepository
                .findByEmailAndCodeAndVerifiedFalse(email, code);
        
        if (verificationOpt.isEmpty()) {
            // Check if there's any pending verification for this email
            Optional<EmailVerification> anyVerificationOpt = verificationRepository
                    .findTopByEmailAndVerifiedFalseOrderByCreatedAtDesc(email);
            
            if (anyVerificationOpt.isPresent()) {
                EmailVerification verification = anyVerificationOpt.get();
                verification.incrementAttempts();
                verificationRepository.save(verification);
                
                if (verification.hasExceededMaxAttempts()) {
                    throw new InvalidVerificationCodeException("Too many failed attempts. Please request a new code.");
                }
            }
            
            throw new VerificationCodeNotFoundException("Invalid verification code");
        }
        
        EmailVerification verification = verificationOpt.get();
        
        // Check if expired
        if (verification.isExpired()) {
            throw new VerificationCodeExpiredException("Verification code has expired. Please request a new one.");
        }
        
        // Check attempts
        if (verification.hasExceededMaxAttempts()) {
            throw new InvalidVerificationCodeException("Too many failed attempts. Please request a new code.");
        }
        
        // Mark as verified
        verification.setVerified(true);
        verificationRepository.save(verification);
        
        // Update user
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setEmailVerified(true);
            user.setEmailVerifiedAt(LocalDateTime.now());
            userRepository.save(user);
            
            // Send welcome email
            emailService.sendWelcomeEmail(email, user.getFirstName());
        }
        
        log.info("Email verified successfully for: {}", email);
        return true;
    }
    
    private String generateVerificationCode() {
        // Generate a 6-digit code
        return String.format("%06d", secureRandom.nextInt(1000000));
    }
    
    // Cleanup expired verification codes every hour
    @Scheduled(fixedRate = 3600000) // 1 hour in milliseconds
    public void cleanupExpiredVerifications() {
        verificationRepository.deleteExpiredVerifications(LocalDateTime.now());
        log.debug("Cleaned up expired verification codes");
    }
}
