package com.auth.service.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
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

    @Value("${app.frontend.url:http://localhost:3000}")
    private String frontendUrl;

    public void sendVerificationEmail(String toEmail, String verificationCode, String firstName) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Email Verification - " + appName);
            helper.setText(buildVerificationEmailBody(verificationCode, firstName), true); // true = HTML

            // Attach logo as inline image
            try {
                ClassPathResource logo = new ClassPathResource("static/3DFLY_LOGO.png");
                if (logo.exists()) {
                    helper.addInline("logo", logo);
                }
            } catch (Exception logoError) {
                log.warn("Could not attach logo to email: {}", logoError.getMessage());
            }

            mailSender.send(message);
            log.info("Verification email sent to: {}", toEmail);

        } catch (Exception e) {
            log.error("Failed to send verification email to: {}", toEmail, e);
            throw new RuntimeException("Failed to send verification email", e);
        }
    }
    
    public void sendWelcomeEmail(String toEmail, String firstName) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Welcome to " + appName + "!");
            helper.setText(buildWelcomeEmailBody(firstName), true); // true = HTML

            // Attach logo as inline image
            try {
                ClassPathResource logo = new ClassPathResource("static/3DFLY_LOGO.png");
                if (logo.exists()) {
                    helper.addInline("logo", logo);
                }
            } catch (Exception logoError) {
                log.warn("Could not attach logo to email: {}", logoError.getMessage());
            }

            mailSender.send(message);
            log.info("Welcome email sent to: {}", toEmail);

        } catch (Exception e) {
            log.error("Failed to send welcome email to: {}", toEmail, e);
            // Don't throw exception for welcome email failure
        }
    }

    public void sendPasswordResetEmail(String toEmail, String resetToken, String firstName) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Password Reset Request - " + appName);
            helper.setText(buildPasswordResetEmailBody(resetToken, firstName), true);

            // Attach logo as inline image
            try {
                ClassPathResource logo = new ClassPathResource("static/3DFLY_LOGO.png");
                if (logo.exists()) {
                    helper.addInline("logo", logo);
                }
            } catch (Exception logoError) {
                log.warn("Could not attach logo to email: {}", logoError.getMessage());
            }

            mailSender.send(message);
            log.info("Password reset email sent to: {}", toEmail);

        } catch (Exception e) {
            log.error("Failed to send password reset email to: {}", toEmail, e);
            throw new RuntimeException("Failed to send password reset email", e);
        }
    }

    private String buildVerificationEmailBody(String code, String firstName) {
        return String.format("""
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
            </head>
            <body style="margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Arial, sans-serif; background-color: #f4f4f7;">
                <table width="100%%" cellpadding="0" cellspacing="0" style="background-color: #f4f4f7; padding: 40px 0;">
                    <tr>
                        <td align="center">
                            <table width="600" cellpadding="0" cellspacing="0" style="background-color: #ffffff; border-radius: 16px; box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1); overflow: hidden;">
                                <!-- Header with gradient -->
                                <tr>
                                    <td style="background: linear-gradient(135deg, #222222 0%%, #111111 100%%); padding: 40px 30px; text-align: center;">
                                        <img src="cid:logo" alt="%s Logo" style="height: 60px; margin-bottom: 15px; display: block; margin-left: auto; margin-right: auto;">
                                        <h1 style="color: #ffffff; margin: 0; font-size: 28px; font-weight: 700;">%s</h1>
                                    </td>
                                </tr>

                                <!-- Content -->
                                <tr>
                                    <td style="padding: 40px 30px;">
                                        <h2 style="color: #333333; margin: 0 0 20px 0; font-size: 24px;">Hi %s! 👋</h2>
                                        <p style="color: #555555; font-size: 16px; line-height: 1.6; margin: 0 0 20px 0;">
                                            Welcome to <strong>%s</strong>! We're excited to have you on board. 🎉
                                        </p>
                                        <p style="color: #555555; font-size: 16px; line-height: 1.6; margin: 0 0 30px 0;">
                                            To complete your registration and secure your account, please use the verification code below:
                                        </p>

                                        <!-- Verification Code Box -->
                                        <table width="100%%" cellpadding="0" cellspacing="0">
                                            <tr>
                                                <td align="center" style="padding: 20px 0;">
                                                    <div style="background: linear-gradient(135deg, #222222 0%%, #111111 100%%); border-radius: 12px; padding: 25px; display: inline-block;">
                                                        <p style="color: #ffffff; margin: 0 0 10px 0; font-size: 14px; font-weight: 600; text-transform: uppercase; letter-spacing: 1px;">Verification Code</p>
                                                        <p style="color: #ffffff; margin: 0; font-size: 36px; font-weight: 700; letter-spacing: 8px; font-family: 'Courier New', monospace;">%s</p>
                                                    </div>
                                                </td>
                                            </tr>
                                        </table>

                                        <p style="color: #999999; font-size: 14px; line-height: 1.6; margin: 30px 0 0 0; text-align: center;">
                                            ⏱️ This code will expire in <strong>15 minutes</strong>
                                        </p>

                                        <!-- Security Notice -->
                                        <table width="100%%" cellpadding="0" cellspacing="0" style="margin-top: 30px;">
                                            <tr>
                                                <td style="background-color: #f8f9fa; border-radius: 8px; padding: 20px;">
                                                    <p style="color: #666666; font-size: 14px; line-height: 1.6; margin: 0;">
                                                        🔒 <strong>Security tip:</strong> If you didn't create an account with us, please ignore this email. Your account will not be created without verification.
                                                    </p>
                                                </td>
                                            </tr>
                                        </table>
                                    </td>
                                </tr>

                                <!-- Footer -->
                                <tr>
                                    <td style="background-color: #f8f9fa; padding: 30px; text-align: center; border-top: 1px solid #e0e0e0;">
                                        <p style="color: #999999; font-size: 14px; margin: 0 0 10px 0;">
                                            Best regards,<br>
                                            <strong>%s Team</strong>
                                        </p>
                                        <p style="color: #cccccc; font-size: 12px; margin: 0;">
                                            This is an automated message. Please do not reply to this email.
                                        </p>
                                    </td>
                                </tr>
                            </table>
                        </td>
                    </tr>
                </table>
            </body>
            </html>
            """,
            appName, appName, firstName, appName, code, appName
        );
    }

    private String buildWelcomeEmailBody(String firstName) {
        return String.format("""
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
            </head>
            <body style="margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Arial, sans-serif; background-color: #f4f4f7;">
                <table width="100%%" cellpadding="0" cellspacing="0" style="background-color: #f4f4f7; padding: 40px 0;">
                    <tr>
                        <td align="center">
                            <table width="600" cellpadding="0" cellspacing="0" style="background-color: #ffffff; border-radius: 16px; box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1); overflow: hidden;">
                                <!-- Header with gradient -->
                                <tr>
                                    <td style="background: linear-gradient(135deg, #222222 0%%, #111111 100%%); padding: 40px 30px; text-align: center;">
                                        <img src="cid:logo" alt="%s Logo" style="height: 60px; margin-bottom: 15px; display: block; margin-left: auto; margin-right: auto;">
                                        <h1 style="color: #ffffff; margin: 0; font-size: 28px; font-weight: 700;">%s</h1>
                                    </td>
                                </tr>

                                <!-- Content -->
                                <tr>
                                    <td style="padding: 40px 30px; text-align: center;">
                                        <!-- Success Icon -->
                                        <table cellpadding="0" cellspacing="0" style="margin: 0 auto 30px;">
                                            <tr>
                                                <td align="center" style="width: 80px; height: 80px; background: #10b981; border-radius: 50%%; text-align: center; vertical-align: middle;">
                                                    <span style="color: #ffffff; font-size: 48px; line-height: 80px;">✓</span>
                                                </td>
                                            </tr>
                                        </table>

                                        <h2 style="color: #333333; margin: 0 0 20px 0; font-size: 28px;">Welcome, %s! 🎉</h2>
                                        <p style="color: #555555; font-size: 18px; line-height: 1.6; margin: 0 0 20px 0;">
                                            Your email has been <strong style="color: #222222;">verified successfully!</strong>
                                        </p>
                                        <p style="color: #555555; font-size: 16px; line-height: 1.6; margin: 0 0 30px 0;">
                                            Your account is now active and ready to use. We're thrilled to have you as part of the <strong>%s</strong> community!
                                        </p>

                                        <!-- Call to Action -->
                                        <table width="100%%" cellpadding="0" cellspacing="0" style="margin: 20px 0;">
                                            <tr>
                                                <td align="center" style="text-align: center !important;">
                                                    <table cellpadding="0" cellspacing="0" style="margin: 0 auto;">
                                                        <tr>
                                                            <td align="center" style="background: linear-gradient(135deg, #222222 0%%, #111111 100%%); border-radius: 8px;">
                                                                <a href="http://localhost:8080" style="color: #ffffff; text-decoration: none; padding: 15px 40px; font-size: 16px; font-weight: 600; display: block;">
                                                                    Get Started
                                                                </a>
                                                            </td>
                                                        </tr>
                                                    </table>
                                                </td>
                                            </tr>
                                        </table>

                                        <!-- Info Box -->
                                        <table width="100%%" cellpadding="0" cellspacing="0" style="margin-top: 30px;">
                                            <tr>
                                                <td align="center" style="text-align: center !important; padding: 0 10px;">
                                                    <table width="100%%" cellpadding="0" cellspacing="0" style="background-color: #f8f9fa; border-radius: 8px; max-width: 500px; margin: 0 auto;">
                                                        <tr>
                                                            <td style="padding: 25px; text-align: left;">
                                                                <h3 style="color: #333333; margin: 0 0 15px 0; font-size: 18px;">What's Next?</h3>
                                                                <ul style="color: #666666; font-size: 14px; line-height: 1.8; margin: 0; padding-left: 20px;">
                                                                    <li>Complete your profile</li>
                                                                    <li>Explore our features</li>
                                                                    <li>Connect with the community</li>
                                                                </ul>
                                                            </td>
                                                        </tr>
                                                    </table>
                                                </td>
                                            </tr>
                                        </table>

                                        <p style="color: #999999; font-size: 14px; line-height: 1.6; margin: 30px 0 0 0;">
                                            Need help? Feel free to reach out to our support team anytime.
                                        </p>
                                    </td>
                                </tr>

                                <!-- Footer -->
                                <tr>
                                    <td style="background-color: #f8f9fa; padding: 30px; text-align: center; border-top: 1px solid #e0e0e0;">
                                        <p style="color: #999999; font-size: 14px; margin: 0 0 10px 0;">
                                            Best regards,<br>
                                            <strong>%s Team</strong>
                                        </p>
                                        <p style="color: #cccccc; font-size: 12px; margin: 0;">
                                            This is an automated message. Please do not reply to this email.
                                        </p>
                                    </td>
                                </tr>
                            </table>
                        </td>
                    </tr>
                </table>
            </body>
            </html>
            """,
            appName, appName, firstName, appName, appName
        );
    }

    private String buildPasswordResetEmailBody(String resetToken, String firstName) {
        String resetUrl = frontendUrl + "/reset-password?token=" + resetToken;

        return String.format("""
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
            </head>
            <body style="margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Arial, sans-serif; background-color: #f4f4f7;">
                <table width="100%%" cellpadding="0" cellspacing="0" style="background-color: #f4f4f7; padding: 40px 0;">
                    <tr>
                        <td align="center">
                            <table width="600" cellpadding="0" cellspacing="0" style="background-color: #ffffff; border-radius: 16px; box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1); overflow: hidden;">
                                <!-- Header with gradient -->
                                <tr>
                                    <td style="background: linear-gradient(135deg, #222222 0%%, #111111 100%%); padding: 40px 30px; text-align: center;">
                                        <img src="cid:logo" alt="%s Logo" style="height: 60px; margin-bottom: 15px; display: block; margin-left: auto; margin-right: auto;">
                                        <h1 style="color: #ffffff; margin: 0; font-size: 28px; font-weight: 700;">%s</h1>
                                    </td>
                                </tr>

                                <!-- Content -->
                                <tr>
                                    <td style="padding: 40px 30px;">
                                        <h2 style="color: #333333; margin: 0 0 20px 0; font-size: 24px;">Hi %s! 🔒</h2>
                                        <p style="color: #555555; font-size: 16px; line-height: 1.6; margin: 0 0 20px 0;">
                                            We received a request to reset your password for your <strong>%s</strong> account.
                                        </p>
                                        <p style="color: #555555; font-size: 16px; line-height: 1.6; margin: 0 0 30px 0;">
                                            Click the button below to reset your password. This link will expire in <strong>1 hour</strong>.
                                        </p>

                                        <!-- Reset Button -->
                                        <table width="100%%" cellpadding="0" cellspacing="0" style="margin: 20px 0;">
                                            <tr>
                                                <td align="center" style="text-align: center !important;">
                                                    <table cellpadding="0" cellspacing="0" style="margin: 0 auto;">
                                                        <tr>
                                                            <td align="center" style="background: linear-gradient(135deg, #222222 0%%, #111111 100%%); border-radius: 8px;">
                                                                <a href="%s" style="color: #ffffff; text-decoration: none; padding: 15px 40px; font-size: 16px; font-weight: 600; display: block;">
                                                                    Reset Password
                                                                </a>
                                                            </td>
                                                        </tr>
                                                    </table>
                                                </td>
                                            </tr>
                                        </table>

                                        <p style="color: #999999; font-size: 14px; line-height: 1.6; margin: 30px 0 0 0; text-align: center;">
                                            Or copy and paste this link into your browser:
                                        </p>
                                        <p style="color: #666666; font-size: 13px; line-height: 1.6; margin: 10px 0 30px 0; text-align: center; word-break: break-all;">
                                            %s
                                        </p>

                                        <!-- Security Warning -->
                                        <table width="100%%" cellpadding="0" cellspacing="0" style="margin-top: 30px;">
                                            <tr>
                                                <td style="background-color: #fff3cd; border-left: 4px solid #ffc107; border-radius: 8px; padding: 20px;">
                                                    <p style="color: #856404; font-size: 14px; line-height: 1.6; margin: 0;">
                                                        ⚠️ <strong>Security Notice:</strong> If you didn't request a password reset, please ignore this email. Your password will remain unchanged. For security reasons, consider changing your password if you suspect unauthorized access.
                                                    </p>
                                                </td>
                                            </tr>
                                        </table>

                                        <table width="100%%" cellpadding="0" cellspacing="0" style="margin-top: 20px;">
                                            <tr>
                                                <td style="background-color: #f8f9fa; border-radius: 8px; padding: 20px;">
                                                    <p style="color: #666666; font-size: 14px; line-height: 1.6; margin: 0;">
                                                        🔒 <strong>Security tip:</strong> Never share your password reset link with anyone. We will never ask for your password via email.
                                                    </p>
                                                </td>
                                            </tr>
                                        </table>
                                    </td>
                                </tr>

                                <!-- Footer -->
                                <tr>
                                    <td style="background-color: #f8f9fa; padding: 30px; text-align: center; border-top: 1px solid #e0e0e0;">
                                        <p style="color: #999999; font-size: 14px; margin: 0 0 10px 0;">
                                            Best regards,<br>
                                            <strong>%s Team</strong>
                                        </p>
                                        <p style="color: #cccccc; font-size: 12px; margin: 0;">
                                            This is an automated message. Please do not reply to this email.
                                        </p>
                                    </td>
                                </tr>
                            </table>
                        </td>
                    </tr>
                </table>
            </body>
            </html>
            """,
            appName, appName, firstName, appName, resetUrl, resetUrl, appName
        );
    }
}
