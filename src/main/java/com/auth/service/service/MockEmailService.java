package com.auth.service.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@ConditionalOnProperty(value = "app.email.mock", havingValue = "true", matchIfMissing = true)
public class MockEmailService implements IEmailService {
    
    @Override
    public void sendVerificationEmail(String toEmail, String verificationCode, String firstName) {
        log.info("📧 [MOCK EMAIL] Verification Email");
        log.info("═══════════════════════════════════════");
        log.info("To: {}", toEmail);
        log.info("Subject: Email Verification - Authentication Service");
        log.info("═══════════════════════════════════════");
        log.info("Hi {},", firstName);
        log.info("");
        log.info("Welcome to Authentication Service! 🎉");
        log.info("");
        log.info("Your verification code is: {}", verificationCode);
        log.info("");
        log.info("This code will expire in 15 minutes.");
        log.info("═══════════════════════════════════════");
        
        // For development UI testing - also show in a more prominent way
        System.out.println("\n" + "=".repeat(50));
        System.out.println("🔐 EMAIL VERIFICATION CODE: " + verificationCode);
        System.out.println("📧 For: " + toEmail);
        System.out.println("=".repeat(50) + "\n");
    }
    
    @Override
    public void sendWelcomeEmail(String toEmail, String firstName) {
        log.info("📧 [MOCK EMAIL] Welcome Email");
        log.info("═══════════════════════════════════════");
        log.info("To: {}", toEmail);
        log.info("Subject: Welcome to Authentication Service!");
        log.info("═══════════════════════════════════════");
        log.info("Hi {},", firstName);
        log.info("");
        log.info("Your email has been verified successfully! 🎉");
        log.info("");
        log.info("Welcome to Authentication Service!");
        log.info("Your account is now active and ready to use.");
        log.info("═══════════════════════════════════════");
    }

    @Override
    public void sendPasswordResetEmail(String toEmail, String resetToken, String firstName) {
        log.info("📧 [MOCK EMAIL] Password Reset Email");
        log.info("═══════════════════════════════════════");
        log.info("To: {}", toEmail);
        log.info("Subject: Password Reset Request - Authentication Service");
        log.info("═══════════════════════════════════════");
        log.info("Hi {},", firstName);
        log.info("");
        log.info("We received a request to reset your password. 🔒");
        log.info("");
        log.info("Reset Token: {}", resetToken);
        log.info("Reset URL: http://localhost:3000/reset-password?token={}", resetToken);
        log.info("");
        log.info("This link will expire in 1 hour.");
        log.info("═══════════════════════════════════════");

        // For development UI testing - also show in a more prominent way
        System.out.println("\n" + "=".repeat(50));
        System.out.println("🔐 PASSWORD RESET TOKEN: " + resetToken);
        System.out.println("📧 For: " + toEmail);
        System.out.println("🔗 URL: http://localhost:3000/reset-password?token=" + resetToken);
        System.out.println("=".repeat(50) + "\n");
    }
}
