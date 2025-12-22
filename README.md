# Authentication Service

A secure, production-ready authentication service built with Spring Boot 3, featuring email/password authentication and JWT tokens.

## 🚀 Features

- **Secure Password Storage**: Passwords are hashed using BCrypt with strength 12
- **JWT Authentication**: Stateless authentication with configurable expiration
- **Email Validation**: Proper email format validation and uniqueness
- **Role-Based Access**: Support for USER and ADMIN roles
- **Comprehensive Security**: Spring Security integration with CSRF protection
- **Input Validation**: Request validation with detailed error responses
- **Global Exception Handling**: Centralized error handling with proper HTTP status codes
- **Production Ready**: Separate configurations for development and production

## 📋 API Endpoints

### Authentication Endpoints (Public)
- `POST /api/auth/register` - Register a new user
- `POST /api/auth/login` - Login with email/password
- `GET /api/auth/health` - Health check

### User Endpoints (Protected)
- `GET /api/users/me` - Get current user profile

### Development Tools
- `GET /h2-console/**` - H2 database console (development only)
- `GET /actuator/health` - Application health check

## 🛡️ Security Features

### Password Security
- **BCrypt Hashing**: Passwords are hashed with BCrypt using strength 12
- **Never Stored in Plain Text**: Original passwords are never stored
- **Validation**: Minimum 8 characters required
- **Hidden in JSON**: Password fields are excluded from JSON responses

### JWT Security
- **Stateless Authentication**: No server-side session storage
- **Configurable Expiration**: Token expiration time can be configured
- **Secure Signing**: Tokens are signed with a secret key
- **Bearer Token Format**: Standard Authorization header format

### Database Security
- **Unique Email Constraint**: Prevents duplicate registrations
- **User Status Fields**: Support for account locking, expiration, etc.
- **Audit Fields**: Track creation and last login times

## 🏃‍♂️ Getting Started

### Prerequisites
- Java 17 or later
- Gradle 7.0 or later

### Running the Application

#### Development Mode
```bash
./gradlew bootRun
```

#### Production Mode
```bash
./gradlew bootRun --args='--spring.profiles.active=prod'
```

### Environment Variables (Production)
```bash
DATABASE_URL=jdbc:postgresql://localhost:5432/authdb
DATABASE_USERNAME=auth_user
DATABASE_PASSWORD=secure_password
JWT_SECRET=your-very-secure-jwt-secret-key-here
JWT_EXPIRATION=86400000
JWT_REFRESH_EXPIRATION=604800000
```

## 📝 API Usage Examples

### Register a New User
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "John",
    "lastName": "Doe",
    "email": "john.doe@example.com",
    "password": "securePassword123",
    "confirmPassword": "securePassword123"
  }'
```

### Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john.doe@example.com",
    "password": "securePassword123"
  }'
```

### Access Protected Endpoint
```bash
curl -X GET http://localhost:8080/api/users/me \
  -H "Authorization: Bearer YOUR_JWT_TOKEN_HERE"
```

## 📊 Response Examples

### Successful Registration/Login Response
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400,
  "user": {
    "id": 1,
    "email": "john.doe@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "fullName": "John Doe",
    "role": "USER",
    "createdAt": "2024-01-15T10:30:00",
    "lastLoginAt": "2024-01-15T10:30:00"
  }
}
```

### Error Response
```json
{
  "message": "Email is already registered",
  "status": 409,
  "timestamp": "2024-01-15T10:30:00"
}
```

### Validation Error Response
```json
{
  "message": "Validation failed",
  "status": 400,
  "timestamp": "2024-01-15T10:30:00",
  "details": {
    "email": "Email must be valid",
    "password": "Password must be at least 8 characters"
  }
}
```

## 🏗️ Architecture

### Security Layer
- **JwtAuthenticationFilter**: Validates JWT tokens on each request
- **SecurityConfig**: Configures Spring Security settings
- **PasswordEncoder**: BCrypt password hashing

### Service Layer
- **AuthService**: Handles registration and login logic
- **JwtService**: Generates and validates JWT tokens
- **UserDetailsServiceImpl**: Loads user details for Spring Security

### Data Layer
- **User Entity**: User model with security fields
- **UserRepository**: Data access layer

### Web Layer
- **AuthController**: Authentication endpoints
- **UserController**: User management endpoints
- **GlobalExceptionHandler**: Centralized error handling

## 🛠️ Configuration

### JWT Configuration
```properties
app.jwt.secret=your-secret-key-here
app.jwt.expiration=86400000  # 24 hours
app.jwt.refresh-expiration=604800000  # 7 days
```

### Database Configuration
```properties
# Development (H2)
spring.datasource.url=jdbc:h2:mem:authdb
spring.h2.console.enabled=true

# Production (PostgreSQL)
spring.datasource.url=jdbc:postgresql://localhost:5432/authdb
spring.datasource.username=auth_user
spring.datasource.password=secure_password
```

## 🧪 Testing

### Run Tests
```bash
./gradlew test
```

### Manual Testing
1. Start the application
2. Open H2 console at `http://localhost:8080/h2-console`
3. Use the API endpoints with curl or Postman

## 🚀 Deployment

### Building for Production
```bash
./gradlew build -Pprod
```

### Docker Deployment
```bash
# Build image
docker build -t auth-service .

# Run container
docker run -p 8080:8080 -e SPRING_PROFILES_ACTIVE=prod auth-service
```

## 🔒 Security Best Practices Implemented

1. **Password Hashing**: BCrypt with high cost factor
2. **JWT Security**: Proper token validation and expiration
3. **Input Validation**: Comprehensive request validation
4. **Error Handling**: No sensitive information in error responses
5. **CORS Configuration**: Configurable cross-origin requests
6. **Production Security**: Separate security configurations

## 📚 Technologies Used

- **Spring Boot 3.2**: Modern Java framework
- **Spring Security 6**: Security framework
- **JWT (JJWT)**: JSON Web Token implementation
- **Spring Data JPA**: Data access layer
- **H2 Database**: In-memory database for development
- **PostgreSQL**: Production database
- **BCrypt**: Password hashing
- **Lombok**: Boilerplate code reduction
- **Gradle**: Build automation

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests for new functionality
5. Submit a pull request

## 📄 License

This project is licensed under the MIT License.
