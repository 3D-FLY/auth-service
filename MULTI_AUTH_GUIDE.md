# 🔐 Multi-Authentication Service Guide

This guide explains how to use the new multi-authentication system that supports multiple authentication providers using the Factory Pattern.

## 🏗️ Architecture Overview

The authentication system now uses a **Strategy Pattern** with a **Factory** to support multiple authentication types:

### Components:

1. **AuthenticationStrategy Interface** - Defines the contract for all auth methods
2. **Concrete Strategies** - Implementation for each auth type (Email/Password, Google, etc.)
3. **AuthenticationStrategyFactory** - Factory to get the right strategy based on auth type
4. **MultiAuthService** - Orchestrates authentication using the factory
5. **Enhanced Controllers** - Support multiple auth types via the factory

## 🔧 Supported Authentication Types

### 1. **Email & Password** (`EMAIL_PASSWORD`)
- ✅ **Available**: Always available
- ✅ **Email Verification**: Supported
- ✅ **Features**: Registration, login, email verification, password reset

### 2. **Google OAuth** (`GOOGLE`)
- ⚙️ **Configuration Required**: Needs Google Client ID
- ❌ **Email Verification**: Not needed (Google handles it)
- ✅ **Features**: One-click sign-in/sign-up, automatic account creation

### 3. **Future Auth Types** (`FACEBOOK`, `GITHUB`)
- 🔮 **Planned**: Easy to add new strategies
- 🏗️ **Extensible**: Just implement `AuthenticationStrategy` interface

## 🚀 How It Works

### Strategy Pattern Implementation:

```java
// 1. Define strategy interface
public interface AuthenticationStrategy {
    AuthenticationType getAuthenticationType();
    AuthenticationResult register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
}

// 2. Implement concrete strategies
@Component
public class EmailPasswordAuthenticationStrategy implements AuthenticationStrategy {
    // Email/password specific logic
}

@Component
public class GoogleAuthenticationStrategy implements AuthenticationStrategy {
    // Google OAuth specific logic
}

// 3. Factory selects the right strategy
@Component
public class AuthenticationStrategyFactory {
    public AuthenticationStrategy getStrategy(AuthenticationType type) {
        return strategies.get(type);
    }
}
```

## 📋 API Endpoints

### Get Available Auth Types
```bash
GET /api/auth/types

Response:
{
  "EMAIL_PASSWORD": {
    "type": "EMAIL_PASSWORD",
    "displayName": "Email & Password Authentication",
    "supportsEmailVerification": true,
    "requiresAdditionalSetup": false,
    "available": true
  },
  "GOOGLE": {
    "type": "GOOGLE", 
    "displayName": "Google OAuth Authentication",
    "supportsEmailVerification": false,
    "requiresAdditionalSetup": true,
    "available": false
  }
}
```

### Registration (Email/Password)
```bash
POST /api/auth/register
Content-Type: application/json

{
  "firstName": "John",
  "lastName": "Doe", 
  "email": "john@example.com",
  "password": "password123",
  "confirmPassword": "password123",
  "authenticationType": "EMAIL_PASSWORD"
}

Response:
{
  "message": "Registration successful. Please check your email for verification code."
}
```

### Login (Email/Password)
```bash
POST /api/auth/login
Content-Type: application/json

{
  "email": "john@example.com",
  "password": "password123",
  "authenticationType": "EMAIL_PASSWORD"
}

Response:
{
  "token": "eyJ...",
  "tokenType": "Bearer",
  "expiresIn": 86400,
  "user": { ... }
}
```

### Google Authentication
```bash
POST /api/auth/google
Content-Type: application/json

{
  "idToken": "google-id-token-here"
}

Response:
{
  "token": "eyJ...",
  "tokenType": "Bearer", 
  "expiresIn": 86400,
  "user": { ... }
}
```

## 🎨 UI Features

### Multi-Provider Interface:
- ✅ **Google Sign-In Button** - One-click authentication
- ✅ **Email/Password Form** - Traditional registration/login
- ✅ **Dynamic Availability** - Shows only configured auth methods
- ✅ **Seamless UX** - Same interface for all auth types

### Updated UI Flow:
1. **Load Auth Types**: Check which methods are available
2. **Show Options**: Display appropriate sign-in buttons
3. **Handle Results**: Process both immediate and verification-required flows
4. **Unified Experience**: Same result regardless of auth method

## 🔧 Configuration

### Google OAuth Setup:

1. **Google Cloud Console**:
   - Create a new project or select existing
   - Enable Google+ API
   - Create OAuth 2.0 credentials
   - Add authorized origins: `http://localhost:8080`

2. **Environment Variable**:
   ```bash
   export GOOGLE_CLIENT_ID=your-google-client-id.googleusercontent.com
   ```

3. **Application Properties**:
   ```properties
   app.google.client-id=${GOOGLE_CLIENT_ID:}
   ```

### Adding New Auth Providers:

1. **Create Strategy Implementation**:
   ```java
   @Component
   public class FacebookAuthenticationStrategy implements AuthenticationStrategy {
       @Override
       public AuthenticationType getAuthenticationType() {
           return AuthenticationType.FACEBOOK;
       }
       
       // Implement other methods...
   }
   ```

2. **Add to Enum**:
   ```java
   public enum AuthenticationType {
       EMAIL_PASSWORD("EMAIL_PASSWORD", "Email & Password"),
       GOOGLE("GOOGLE", "Google OAuth"),
       FACEBOOK("FACEBOOK", "Facebook OAuth"), // New
   }
   ```

3. **Auto-Registration**: Spring will automatically register the new strategy!

## 🧪 Testing

### Test All Auth Types:
```bash
# Check available types
curl http://localhost:8080/api/auth/types

# Test email/password registration
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "John",
    "lastName": "Doe",
    "email": "test@example.com",
    "password": "password123", 
    "confirmPassword": "password123",
    "authenticationType": "EMAIL_PASSWORD"
  }'

# Test Google auth (needs valid ID token)
curl -X POST http://localhost:8080/api/auth/google \
  -H "Content-Type: application/json" \
  -d '{"idToken": "google-id-token"}'
```

## ✨ Benefits of This Architecture

### 1. **Extensibility**
- ✅ Add new auth providers easily
- ✅ No changes to existing code
- ✅ Factory automatically discovers new strategies

### 2. **Maintainability** 
- ✅ Each auth type in separate class
- ✅ Clear separation of concerns
- ✅ Easy to test individual strategies

### 3. **Flexibility**
- ✅ Configure auth types at runtime
- ✅ Enable/disable providers dynamically
- ✅ Provider-specific features (email verification)

### 4. **User Experience**
- ✅ Consistent API across auth types
- ✅ Unified error handling
- ✅ Seamless UI experience

## 🚀 Development Workflow

### Current Status:
1. ✅ **Email/Password**: Fully functional with email verification
2. 🔧 **Google OAuth**: Structure ready, needs Google Client ID configuration
3. 🔮 **Future Providers**: Easy to add (Facebook, GitHub, Apple, etc.)

### Next Steps:
1. **Configure Google**: Add Google Client ID for full Google auth
2. **Add Providers**: Implement additional OAuth providers as needed
3. **Enhanced UI**: Add provider-specific UI customizations

The multi-authentication system is now ready and easily extensible for any authentication provider you want to support!
