#!/bin/bash

# Test Script for Forgot Password API
echo "========================================="
echo "Testing Forgot Password Flow"
echo "========================================="
echo ""

BASE_URL="http://localhost:8080/api/auth"

# Step 1: Register a test user first
echo "Step 1: Registering test user..."
REGISTER_RESPONSE=$(curl -s -X POST "$BASE_URL/register" \
  -H "Content-Type: application/json" \
  -d '{
    "email": "testuser@example.com",
    "password": "OldPassword123",
    "confirmPassword": "OldPassword123",
    "firstName": "Test",
    "lastName": "User",
    "role": "SELLER",
    "authenticationType": "EMAIL_PASSWORD"
  }')

echo "Register Response: $REGISTER_RESPONSE"
echo ""

# Wait a bit
sleep 2

# Step 2: Request password reset
echo "Step 2: Requesting password reset..."
FORGOT_RESPONSE=$(curl -s -X POST "$BASE_URL/forgot-password" \
  -H "Content-Type: application/json" \
  -d '{
    "email": "testuser@example.com"
  }')

echo "Forgot Password Response: $FORGOT_RESPONSE"
echo ""

echo "========================================="
echo "IMPORTANT: Check the console output for the password reset token"
echo "The token will be displayed like: 🔐 PASSWORD RESET TOKEN: [token]"
echo ""
echo "Then you can test these endpoints:"
echo ""
echo "1. Validate token:"
echo "   curl -X POST $BASE_URL/validate-reset-token \\"
echo "     -H 'Content-Type: application/json' \\"
echo "     -d '{\"token\": \"YOUR_TOKEN_HERE\"}'"
echo ""
echo "2. Reset password:"
echo "   curl -X POST $BASE_URL/reset-password \\"
echo "     -H 'Content-Type: application/json' \\"
echo "     -d '{\"token\": \"YOUR_TOKEN_HERE\", \"newPassword\": \"NewPassword123\", \"confirmPassword\": \"NewPassword123\"}'"
echo ""
echo "3. Login with new password:"
echo "   curl -X POST $BASE_URL/login \\"
echo "     -H 'Content-Type: application/json' \\"
echo "     -d '{\"email\": \"testuser@example.com\", \"password\": \"NewPassword123\", \"authenticationType\": \"EMAIL_PASSWORD\"}'"
echo "========================================="
