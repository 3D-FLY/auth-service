package com.auth.service.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(value = "app.email.mock", havingValue = "false", matchIfMissing = false)
public class EmailService implements IEmailService {
    
    protected final JavaMailSender mailSender;
    
    @Value("${spring.mail.from:noreply@authservice.com}")
    private String fromEmail;
    
    @Value("${app.name:Authentication Service}")
    private String appName;
    
    public void sendVerificationEmail(String toEmail, String verificationCode, String firstName) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Email Verification - " + appName);
            message.setText(buildVerificationEmailBody(verificationCode, firstName));
            
            mailSender.send(message);
            log.info("Verification email sent to: {}", toEmail);
            
        } catch (Exception e) {
            log.error("Failed to send verification email to: {}", toEmail, e);
            throw new RuntimeException("Failed to send verification email", e);
        }
    }
    
    public void sendWelcomeEmail(String toEmail, String firstName) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Welcome to " + appName + "!");
            message.setText(buildWelcomeEmailBody(firstName));
            
            mailSender.send(message);
            log.info("Welcome email sent to: {}", toEmail);
            
        } catch (Exception e) {
            log.error("Failed to send welcome email to: {}", toEmail, e);
            // Don't throw exception for welcome email failure
        }
    }
    
    private String buildVerificationEmailBody(String code, String firstName) {
        return String.format("""
            Hi %s,
            
            Welcome to %s! 🎉
            
            To complete your registration and secure your account, please verify your email address using the code below:
            
            Verification Code: %s
            
            This code will expire in 15 minutes for security reasons.
            
            If you didn't create an account with us, please ignore this email.
            
            Best regards,
            %s Team
            
            ---
            This is an automated message. Please do not reply to this email.
            """, 
            firstName, appName, code, appName
        );
    }
    
    private String buildWelcomeEmailBody(String firstName) {
        return String.format("""
            Hi %s,
            
            Your email has been verified successfully! 🎉
            
            Welcome to %s! Your account is now active and ready to use.
            
            Thank you for joining us. If you have any questions or need assistance, 
            please don't hesitate to reach out to our support team.
            
            Best regards,
            %s Team
            
            ---
            This is an automated message. Please do not reply to this email.
            """, 
            firstName, appName, appName
        );
    }
}
