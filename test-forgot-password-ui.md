# Testing Forgot Password UI Flow

## Setup

1. **Start the application:**
```bash
./gradlew bootRun
```

2. **Open the UI:**
Open your browser to: http://localhost:8080

## Test Flow

### Scenario 1: Complete Forgot Password Flow

**Step 1: Navigate to Forgot Password**
- Go to the Login tab
- Click on "Forgot Password?" link
- You should see the "Reset Your Password" form

**Step 2: Request Password Reset**
- Enter an existing email address (e.g., one you registered earlier)
- Click "Send Reset Link"
- You should see: "If an account exists with this email, a password reset link has been sent. Please check your email for the reset link."
- After 3 seconds, you'll be automatically redirected to the reset password form

**Step 3: Check Email/Console**
- If using mock email mode (`app.email.mock=true`), check the console output for:
  ```
  ==================================================
  🔐 PASSWORD RESET TOKEN: [token-here]
  📧 For: user@example.com
  🔗 URL: http://localhost:3000/reset-password?token=[token]
  ==================================================
  ```
- If using real email mode, check your email inbox

**Step 4: Reset Password**
- Copy the token from the console/email
- On the "Create New Password" form:
  - Paste the token in the "Reset Token" field
  - Enter a new password (min 8 characters)
  - Confirm the password
- Click "Reset Password"
- You should see: "Password has been reset successfully. You can now login with your new password."
- After 2 seconds, you'll be redirected to the login page

**Step 5: Login with New Password**
- Login with your email and the new password
- It should work!

---

### Scenario 2: Password Reset via Email Link

**Step 1: Request Reset**
- Click "Forgot Password?" on login page
- Enter your email
- Click "Send Reset Link"

**Step 2: Click Email Link**
- In the email (or console for mock mode), you'll see a URL like:
  `http://localhost:3000/reset-password?token=abc123...`
- Click the link (or manually navigate to `http://localhost:8080?token=abc123...`)

**Step 3: Auto-filled Token**
- The token will be automatically filled in the form
- The token will be validated automatically
- You'll see: "Token is valid! Please enter your new password."
- Enter your new password (twice)
- Click "Reset Password"

**Step 4: Login**
- You'll be redirected to login
- Login with your new password

---

### Scenario 3: Invalid/Expired Token

**Test expired token:**
- Wait more than 1 hour after requesting reset
- Try to use the token
- You should see: "Reset token has expired. Please request a new one."

**Test invalid token:**
- Enter a random/incorrect token
- You should see: "Invalid or expired reset token"

**Test already used token:**
- Use a token that was already used to reset password
- You should see: "Invalid or expired reset token"

---

### Scenario 4: Password Mismatch

- Enter token
- Enter different passwords in "New Password" and "Confirm Password"
- Click "Reset Password"
- You should see: "Passwords do not match"

---

### Scenario 5: Weak Password

- Enter token
- Enter a password with less than 8 characters
- Click "Reset Password"
- You should see: "Password must be at least 8 characters"

---

## UI Features

### Visual Elements Added:

1. **"Forgot Password?" Link**
   - Appears below password field in login form
   - Styled in purple (#667eea) to match theme
   - Hover effect with underline

2. **Forgot Password Form**
   - Clean design matching existing forms
   - Email input field
   - "Send Reset Link" button
   - "← Back to Login" link

3. **Reset Password Form**
   - Token input with monospace font
   - Two password fields (new + confirm)
   - "Reset Password" button
   - "← Back to Login" link

4. **Success/Error Messages**
   - Success: Green background
   - Error: Red background
   - Info: Blue background
   - Auto-hide after 5 seconds for success/info

### User Experience Flow:

1. User clicks "Forgot Password?"
2. Enters email → Gets success message
3. Automatically shown reset form after 3 seconds
4. Can paste token from email or it auto-fills if clicked from email
5. Token validated automatically if from URL
6. Enters new password
7. Success message shown
8. Automatically redirected to login after 2 seconds
9. Can login with new password

---

## API Endpoints Used

1. `POST /api/auth/forgot-password` - Request reset
2. `POST /api/auth/validate-reset-token` - Validate token
3. `POST /api/auth/reset-password` - Reset password

---

## Quick Test Commands

### Using cURL:

**1. Request password reset:**
```bash
curl -X POST http://localhost:8080/api/auth/forgot-password \
  -H "Content-Type: application/json" \
  -d '{"email": "user@example.com"}'
```

**2. Validate token:**
```bash
curl -X POST http://localhost:8080/api/auth/validate-reset-token \
  -H "Content-Type: application/json" \
  -d '{"token": "YOUR_TOKEN_HERE"}'
```

**3. Reset password:**
```bash
curl -X POST http://localhost:8080/api/auth/reset-password \
  -H "Content-Type: application/json" \
  -d '{
    "token": "YOUR_TOKEN_HERE",
    "newPassword": "NewPassword123",
    "confirmPassword": "NewPassword123"
  }'
```

---

## Troubleshooting

**Issue: "Network error" message**
- Solution: Make sure backend is running on http://localhost:8080

**Issue: No email received**
- Solution: Check if `app.email.mock=true` in application.properties
- If true, check console output for token
- If false, verify SMTP credentials are correct

**Issue: Token not auto-filling**
- Solution: Make sure you're clicking the link from email
- URL should be: `http://localhost:8080?token=...`
- Token parameter should be in the URL

**Issue: "Token is valid" message not showing**
- Solution: The token might be expired (> 1 hour)
- Request a new password reset

---

## Production Considerations

When deploying to production:

1. Update `app.frontend.url` in `application-prod.properties`:
   ```properties
   app.frontend.url=https://your-production-domain.com
   ```

2. Email links will use the production URL:
   `https://your-production-domain.com/reset-password?token=...`

3. Set `app.email.mock=false` to send real emails

4. Ensure SMTP credentials are configured correctly

---

**Happy Testing! 🚀**
