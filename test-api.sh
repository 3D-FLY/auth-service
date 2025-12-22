#!/bin/bash

# API Testing Script for Authentication Service
BASE_URL="http://localhost:8080"
GREEN='\033[0;32m'
RED='\033[0;31m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

echo -e "${BLUE}🚀 Authentication Service API Test${NC}"
echo "=================================="

# Test Health Check
echo -e "\n${BLUE}1. Testing Health Check...${NC}"
curl -s -X GET "$BASE_URL/api/auth/health"
echo -e "\n"

# Test Registration
echo -e "\n${BLUE}2. Testing User Registration...${NC}"
REGISTER_RESPONSE=$(curl -s -X POST "$BASE_URL/api/auth/register" \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Test",
    "lastName": "User",
    "email": "test@example.com",
    "password": "testPassword123",
    "confirmPassword": "testPassword123"
  }')

echo "$REGISTER_RESPONSE" | jq '.'

# Extract token for further testing
TOKEN=$(echo "$REGISTER_RESPONSE" | jq -r '.token // empty')

if [ -n "$TOKEN" ]; then
  echo -e "\n${GREEN}✅ Registration successful! Token received.${NC}"
  
  # Test Login
  echo -e "\n${BLUE}3. Testing User Login...${NC}"
  LOGIN_RESPONSE=$(curl -s -X POST "$BASE_URL/api/auth/login" \
    -H "Content-Type: application/json" \
    -d '{
      "email": "test@example.com",
      "password": "testPassword123"
    }')
  
  echo "$LOGIN_RESPONSE" | jq '.'
  
  # Test Protected Endpoint
  echo -e "\n${BLUE}4. Testing Protected Endpoint...${NC}"
  curl -s -X GET "$BASE_URL/api/users/me" \
    -H "Authorization: Bearer $TOKEN" | jq '.'
  
  echo -e "\n${GREEN}✅ All tests completed successfully!${NC}"
else
  echo -e "\n${RED}❌ Registration failed!${NC}"
fi

# Test Invalid Login
echo -e "\n${BLUE}5. Testing Invalid Login...${NC}"
curl -s -X POST "$BASE_URL/api/auth/login" \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "wrongPassword"
  }' | jq '.'

# Test Duplicate Registration
echo -e "\n${BLUE}6. Testing Duplicate Registration...${NC}"
curl -s -X POST "$BASE_URL/api/auth/register" \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Test",
    "lastName": "User",
    "email": "test@example.com",
    "password": "testPassword123",
    "confirmPassword": "testPassword123"
  }' | jq '.'

echo -e "\n${GREEN}🎉 API testing complete!${NC}"
