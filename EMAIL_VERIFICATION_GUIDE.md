# 📧 Email Verification Testing Guide

This guide explains how to test the email verification functionality in the Authentication Service.

## 🚀 How Email Verification Works

1. **Registration**: User submits registration form
2. **User Created**: Account created but `enabled = false` and `emailVerified = false`
3. **Verification Email**: 6-digit code sent to user's email (15-minute expiry)
4. **Code Verification**: User enters code to verify email
5. **Account Activation**: Account becomes `enabled = true` and user gets JWT token

## 🧪 Testing in Development

### Mock Email Service

In development mode, emails are not actually sent. Instead:
- Verification codes are displayed in the **console logs**
- Look for the prominent display: `🔐 EMAIL VERIFICATION CODE: 123456`

### Testing Steps

1. **Start the Application**:
   ```bash
   ./gradlew bootRun
   ```

2. **Open the Test UI**:
   ```
   http://localhost:8080/index.html
   ```

3. **Register a New User**:
   - Fill in the registration form
   - Click "Create Account"
   - The form will hide and show email verification section

4. **Get Verification Code**:
   - Check your **terminal/console** where the app is running
   - Look for the line: `🔐 EMAIL VERIFICATION CODE: XXXXXX`
   - Copy the 6-digit code

5. **Verify Email**:
   - Enter the code in the verification input field
   - Click "Verify Email"
   - You should be automatically logged in

6. **Check User Profile**:
   - After verification, you'll see your user profile
   - The account is now active and verified

## 🔧 API Endpoints

### Registration (Step 1)
```bash
POST /api/auth/register
Content-Type: application/json

{
  "firstName": "John",
  "lastName": "Doe",
  "email": "john@example.com",
  "password": "password123",
  "confirmPassword": "password123"
}

Response:
{
  "message": "Registration successful. Please check your email for verification code."
}
```

### Email Verification (Step 2)
```bash
POST /api/auth/verify-email
Content-Type: application/json

{
  "email": "john@example.com",
  "code": "123456"
}

Response:
{
  "token": "eyJ...",
  "tokenType": "Bearer",
  "expiresIn": 86400,
  "user": {
    "id": 1,
    "email": "john@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "fullName": "John Doe",
    "role": "USER",
    "createdAt": "2024-01-15T10:30:00",
    "lastLoginAt": null
  }
}
```

### Resend Verification Code
```bash
POST /api/auth/resend-verification
Content-Type: application/json

{
  "email": "john@example.com"
}

Response:
{
  "message": "Verification code sent successfully. Please check your email."
}
```

### Login (After Verification)
```bash
POST /api/auth/login
Content-Type: application/json

{
  "email": "john@example.com",
  "password": "password123"
}
```

## 🛡️ Security Features

### Verification Code Security
- **6-digit codes**: Randomly generated using SecureRandom
- **15-minute expiry**: Codes automatically expire after 15 minutes
- **Max 5 attempts**: After 5 failed attempts, must request new code
- **One-time use**: Each code can only be used once
- **Automatic cleanup**: Expired codes are cleaned up hourly

### Account Security
- **Disabled by default**: New accounts are disabled until email verification
- **No login before verification**: Users cannot log in with unverified accounts
- **Verification tracking**: Tracks when email was verified

## 🔍 Troubleshooting

### "User not found" Error
- The user might not have been created properly
- Check if email already exists in database

### "Invalid verification code" Error
- Code might be expired (15 minutes)
- Code might have been used already
- Too many failed attempts (max 5)
- Request a new code using resend endpoint

### "Email is already verified" Error
- User's email is already verified
- They can log in directly without verification

### Code Not Appearing in Console
- Make sure you're running in development mode
- Check that `app.email.mock=true` in application.properties
- Look for the `🔐 EMAIL VERIFICATION CODE:` line in console output

## 📱 UI Testing Flow

1. **Go to Registration Tab**
2. **Fill in Details**:
   - First Name: John
   - Last Name: Doe  
   - Email: test@example.com
   - Password: password123
   - Confirm Password: password123

3. **Click "Create Account"**
4. **Check Console for Code**: Look for `🔐 EMAIL VERIFICATION CODE: 123456`
5. **Enter Code in UI**: Type the 6-digit code
6. **Click "Verify Email"**
7. **Success**: You should be logged in and see your profile

## 🌐 Production Setup

For production, set up real SMTP:

```properties
# application-prod.properties
app.email.mock=false
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${MAIL_USERNAME}
spring.mail.password=${MAIL_PASSWORD}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.mail.from=${MAIL_FROM:noreply@yourcompany.com}
```

Environment variables:
```bash
export MAIL_USERNAME=your-email@gmail.com
export MAIL_PASSWORD=your-app-password
export MAIL_FROM=noreply@yourcompany.com
```

## 🎯 Testing Checklist

- [ ] Register new user
- [ ] Verify verification code appears in console
- [ ] Enter correct code - should log in automatically
- [ ] Try invalid code - should show error
- [ ] Try expired code (wait 15 minutes) - should show error
- [ ] Request resend code - new code should appear
- [ ] Try to register with same email - should show "already exists" error
- [ ] Try to log in before verification - should fail
- [ ] Try to log in after verification - should succeed

## 🔗 Related Files

- **UI**: `src/main/resources/static/index.html`
- **Email Service**: `src/main/java/com/auth/service/service/EmailService.java`
- **Mock Email**: `src/main/java/com/auth/service/service/MockEmailService.java`
- **Verification Service**: `src/main/java/com/auth/service/service/EmailVerificationService.java`
- **Auth Controller**: `src/main/java/com/auth/service/controller/AuthController.java`
