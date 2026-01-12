#!/bin/bash

# Production startup script with SSL

echo "🚀 Starting Auth Service in PRODUCTION mode with SSL"

# Set environment variables
export SPRING_PROFILES_ACTIVE=prod

# Database
export DATABASE_URL="jdbc:postgresql://localhost:5432/authdb"
export DATABASE_USERNAME="auth_user"
export DATABASE_PASSWORD="your-secure-password"

# JWT Secret - Generate with: openssl rand -base64 64
export JWT_SECRET="your-strong-jwt-secret-here"

# SSL Keystore Password
export SSL_KEYSTORE_PASSWORD="your-keystore-password"

# Email Configuration
export EMAIL_USERNAME="your-email@gmail.com"
export EMAIL_PASSWORD="your-app-password"

# CORS - Set your frontend domain
export CORS_ALLOWED_ORIGINS="https://your-frontend-domain.com"

# Start the application
./gradlew bootRun --args='--spring.profiles.active=prod'
