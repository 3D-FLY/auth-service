package com.auth.service.service;

public interface IEmailService {
    void sendVerificationEmail(String toEmail, String verificationCode, String firstName);
    void sendWelcomeEmail(String toEmail, String firstName);
    void sendPasswordResetEmail(String toEmail, String resetToken, String firstName);
}
