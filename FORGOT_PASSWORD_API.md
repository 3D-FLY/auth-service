# Forgot Password API Documentation

## Overview

This document describes the forgot password feature that allows users to reset their passwords via email verification.

## Features

- Secure UUID-based reset tokens (36 characters)
- 1-hour token expiration
- Email with styled HTML template matching existing email design
- Email enumeration protection
- One-time use tokens
- Automatic cleanup of expired tokens
- Frontend integration via URL with token parameter

## API Endpoints

### 1. Initiate Password Reset

**Endpoint:** `POST /api/auth/forgot-password`

**Description:** Sends a password reset email to the user if the account exists.

**Request Body:**
```json
{
  "email": "user@example.com"
}
```

**Response Type:** `PasswordResetResponseDTO`

**Response:** (Always returns 200 OK to prevent email enumeration)
```json
{
  "message": "If an account exists with this email, a password reset link has been sent."
}
```

**Example:**
```bash
curl -X POST http://localhost:8080/api/auth/forgot-password \
  -H "Content-Type: application/json" \
  -d '{"email": "user@example.com"}'
```

---

### 2. Validate Reset Token

**Endpoint:** `POST /api/auth/validate-reset-token`

**Description:** Validates that a reset token is valid and not expired.

**Request Body:**
```json
{
  "token": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"
}
```

**Response Type:** `ValidateTokenResponseDTO`

**Response (Success):**
```json
{
  "valid": true,
  "message": "Token is valid"
}
```

**Response (Invalid/Expired):**
```json
{
  "message": "Invalid or expired reset token",
  "status": 400,
  "timestamp": "2026-01-12T10:30:00"
}
```

**Example:**
```bash
curl -X POST http://localhost:8080/api/auth/validate-reset-token \
  -H "Content-Type: application/json" \
  -d '{"token": "a1b2c3d4-e5f6-7890-abcd-ef1234567890"}'
```

---

### 3. Reset Password

**Endpoint:** `POST /api/auth/reset-password`

**Description:** Resets the user's password using a valid reset token.

**Request Body:**
```json
{
  "token": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "newPassword": "NewSecurePassword123",
  "confirmPassword": "NewSecurePassword123"
}
```

**Validation Rules:**
- Token must be valid and not expired
- New password must be at least 8 characters
- New password must match confirm password

**Response (Success):**
```json
{
  "message": "Password has been reset successfully. You can now login with your new password."
}
```

**Response (Error - Password Mismatch):**
```json
{
  "message": "Passwords do not match",
  "status": 400,
  "timestamp": "2026-01-12T10:30:00"
}
```

**Response (Error - Token Expired):**
```json
{
  "message": "Reset token has expired. Please request a new one.",
  "status": 400,
  "timestamp": "2026-01-12T10:30:00"
}
```

**Example:**
```bash
curl -X POST http://localhost:8080/api/auth/reset-password \
  -H "Content-Type: application/json" \
  -d '{
    "token": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
    "newPassword": "NewSecurePassword123",
    "confirmPassword": "NewSecurePassword123"
  }'
```

---

## Email Template

The password reset email follows the same design pattern as your existing verification and welcome emails:

- **Subject:** Password Reset Request - 3D FLY
- **Header:** Dark gradient with embedded logo
- **Content:**
  - Personalized greeting with lock emoji (Hi [FirstName]! 🔒)
  - Clear explanation of the request
  - Prominent "Reset Password" button
  - Fallback URL copy-paste option
  - Security warning in yellow box
  - Security tip in gray box
  - 1-hour expiration notice
- **Footer:** Team signature and automated message disclaimer

**Reset URL Format:**
```
http://localhost:3000/reset-password?token=[UUID_TOKEN]
```

In production:
```
https://your-domain.com/reset-password?token=[UUID_TOKEN]
```

---

## Frontend Integration

### Configuration

Set the frontend URL in `application.properties`:

**Development:**
```properties
app.frontend.url=http://localhost:3000
```

**Production:**
```properties
app.frontend.url=https://your-production-domain.com
```

Or via environment variable:
```bash
export FRONTEND_URL=https://your-production-domain.com
```

### Frontend Flow

1. **User requests password reset:**
   - User enters email on `/forgot-password` page
   - Frontend calls `POST /api/auth/forgot-password`
   - Show success message (don't reveal if email exists)

2. **User receives email:**
   - User clicks reset link in email
   - Redirected to `/reset-password?token=...` on frontend

3. **Frontend validates token:**
   - Extract token from URL query parameter
   - Call `POST /api/auth/validate-reset-token`
   - If valid, show password reset form
   - If invalid/expired, show error and link to request new reset

4. **User submits new password:**
   - User enters new password twice
   - Frontend validates passwords match
   - Call `POST /api/auth/reset-password`
   - On success, redirect to login page

5. **User logs in with new password:**
   - User logs in normally
   - Old password no longer works

---

## Database Schema

**Table:** `password_reset_tokens`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| id | BIGINT | PK, Auto Increment | Primary key |
| email | VARCHAR(255) | NOT NULL, Indexed | User email |
| token | VARCHAR(255) | NOT NULL, UNIQUE, Indexed | UUID reset token |
| created_at | TIMESTAMP | NOT NULL, Default: CURRENT_TIMESTAMP | Creation time |
| expires_at | TIMESTAMP | NOT NULL | Expiration time (1 hour from creation) |
| used | BOOLEAN | NOT NULL, Default: false | Whether token has been used |

**Indexes:**
- `idx_password_reset_tokens_email` - Fast lookups by email
- `idx_password_reset_tokens_token` - Fast lookups by token

---

## Security Features

### 1. Email Enumeration Protection
- Always returns same success message regardless of whether email exists
- Prevents attackers from discovering valid email addresses

### 2. Secure Token Generation
- Uses UUID (Universally Unique Identifier)
- 36 characters long, cryptographically secure
- Virtually impossible to guess or brute force

### 3. Token Expiration
- Tokens expire after 1 hour
- Expired tokens cannot be used
- Reduces window of opportunity for attacks

### 4. One-Time Use
- Tokens can only be used once
- Marked as "used" after successful password reset
- Attempting to reuse a token fails

### 5. Automatic Cleanup
- Scheduled job runs every hour
- Removes expired tokens from database
- Keeps database clean and performant

### 6. Password Validation
- Minimum 8 characters required
- Password confirmation required
- Validated on both frontend and backend

### 7. Public Endpoints
- No authentication required for reset flow
- Token itself serves as authentication
- CSRF protection disabled for these endpoints

---

## Testing

### Manual Testing

1. **Start the application:**
```bash
./gradlew bootRun
```

2. **Run the test script:**
```bash
./test-forgot-password.sh
```

3. **Check console output for reset token:**
```
==================================================
🔐 PASSWORD RESET TOKEN: a1b2c3d4-e5f6-7890-abcd-ef1234567890
📧 For: testuser@example.com
🔗 URL: http://localhost:3000/reset-password?token=a1b2c3d4-e5f6-7890-abcd-ef1234567890
==================================================
```

4. **Use token to test endpoints:**
```bash
# Validate token
curl -X POST http://localhost:8080/api/auth/validate-reset-token \
  -H "Content-Type: application/json" \
  -d '{"token": "YOUR_TOKEN"}'

# Reset password
curl -X POST http://localhost:8080/api/auth/reset-password \
  -H "Content-Type: application/json" \
  -d '{
    "token": "YOUR_TOKEN",
    "newPassword": "NewPassword123",
    "confirmPassword": "NewPassword123"
  }'

# Login with new password
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "testuser@example.com",
    "password": "NewPassword123",
    "authenticationType": "EMAIL_PASSWORD"
  }'
```

### Test Cases

- ✅ Request reset for existing user
- ✅ Request reset for non-existent user (same response)
- ✅ Validate valid token
- ✅ Validate expired token (> 1 hour)
- ✅ Validate already-used token
- ✅ Validate invalid/non-existent token
- ✅ Reset password with valid token
- ✅ Reset password with mismatched passwords
- ✅ Reset password with weak password (< 8 chars)
- ✅ Login with new password after reset
- ✅ Verify old password no longer works
- ✅ Verify email styling matches existing emails

---

## Error Handling

| Scenario | Status Code | Error Message |
|----------|-------------|---------------|
| Invalid email format | 400 | Validation failed: Email must be valid |
| Token not found | 400 | Invalid or expired reset token |
| Token expired | 400 | Reset token has expired. Please request a new one. |
| Token already used | 400 | Invalid or expired reset token |
| Passwords don't match | 400 | Passwords do not match |
| Password too short | 400 | Password must be at least 8 characters |
| User not found (internal) | 400 | User not found |

---

## Configuration Reference

### Required Configuration

**application.properties:**
```properties
# Frontend URL for password reset links
app.frontend.url=${FRONTEND_URL:http://localhost:3000}

# Email configuration (already configured)
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${EMAIL_USERNAME}
spring.mail.password=${EMAIL_PASSWORD}
spring.mail.from=${EMAIL_FROM}

# App name (appears in emails)
app.name=3D FLY

# Mock email mode (false = send real emails)
app.email.mock=false
```

**application-prod.properties:**
```properties
# Production frontend URL
app.frontend.url=${FRONTEND_URL:https://your-frontend-domain.com}
```

---

## Implementation Files

### Created Files:
- `src/main/java/com/auth/service/entity/PasswordResetToken.java`
- `src/main/java/com/auth/service/repository/PasswordResetTokenRepository.java`
- `src/main/java/com/auth/service/service/PasswordResetService.java`
- `src/main/java/com/auth/service/dto/PasswordResetRequestDTO.java`
- `src/main/java/com/auth/service/dto/PasswordResetResponseDTO.java`
- `src/main/java/com/auth/service/dto/ValidateResetTokenRequestDTO.java`
- `src/main/java/com/auth/service/dto/ValidateTokenResponseDTO.java`
- `src/main/java/com/auth/service/dto/ResetPasswordRequestDTO.java`
- `src/main/java/com/auth/service/exception/InvalidResetTokenException.java`
- `src/main/java/com/auth/service/exception/ResetTokenExpiredException.java`
- `src/main/java/com/auth/service/exception/ResetTokenNotFoundException.java`
- `src/main/resources/db/changelog/changes/03-create-password-reset-tokens-table.yaml`

### Modified Files:
- `src/main/java/com/auth/service/controller/AuthController.java`
- `src/main/java/com/auth/service/config/SecurityConfig.java`
- `src/main/java/com/auth/service/service/IEmailService.java`
- `src/main/java/com/auth/service/service/EmailService.java`
- `src/main/java/com/auth/service/service/MockEmailService.java`
- `src/main/java/com/auth/service/exception/GlobalExceptionHandler.java`
- `src/main/resources/db/changelog/db.changelog-master.yaml`
- `src/main/resources/application.properties`
- `src/main/resources/application-prod.properties`

---

## Future Enhancements

### 1. JWT Token Invalidation
Currently, existing JWT tokens remain valid after password reset. To enhance security:

- Add `tokenVersion` field to User entity
- Include token version in JWT claims
- Increment version on password reset
- Validate version in JwtAuthenticationFilter

### 2. Rate Limiting
Add rate limiting to prevent abuse:

- Max 3 password reset requests per 15 minutes per email/IP
- Implement using Redis or in-memory cache
- Return 429 Too Many Requests if exceeded

### 3. Audit Logging
Track all password reset attempts:

- Log all reset requests with timestamp and IP
- Alert on suspicious patterns
- Maintain audit trail for security compliance

### 4. Multi-Factor Authentication
Require additional verification:

- Send SMS/authenticator code before allowing reset
- Add extra layer of security for sensitive accounts

### 5. Password History
Prevent password reuse:

- Store hashed history of last N passwords
- Prevent users from reusing recent passwords
- Enhance password security

---

## Troubleshooting

### Issue: Emails not being sent

**Solution:**
- Check `app.email.mock` is set to `false` in production
- Verify SMTP credentials are correct
- Check email service logs for errors
- Test email configuration with a simple test endpoint

### Issue: Token not found or invalid

**Solution:**
- Check token hasn't expired (1 hour limit)
- Verify token hasn't been used already
- Ensure token is copied correctly (full UUID)
- Check database for token existence

### Issue: Frontend URL incorrect in emails

**Solution:**
- Verify `app.frontend.url` in configuration
- Check environment variable `FRONTEND_URL`
- Restart application after configuration change

### Issue: Scheduled cleanup not running

**Solution:**
- Ensure `@EnableScheduling` is present in main application class
- Check application logs for scheduler initialization
- Verify no exceptions during cleanup execution

---

## Support

For issues or questions:
1. Check the logs for detailed error messages
2. Review this documentation
3. Test with the provided test script
4. Check database state for token records

---

**Last Updated:** January 12, 2026
