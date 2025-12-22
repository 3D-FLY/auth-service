#!/bin/bash

echo "📧 Gmail SMTP Configuration Script"
echo "=================================="
echo ""
echo "Please enter your Gmail credentials:"
echo ""

# Get email address
read -p "📧 Your Gmail address: " EMAIL_ADDRESS

# Get app password (hidden input)
echo "🔐 Your Gmail App Password (16 characters, will be hidden):"
read -s APP_PASSWORD

# Set environment variables
export EMAIL_USERNAME="$EMAIL_ADDRESS"
export EMAIL_PASSWORD="$APP_PASSWORD"
export EMAIL_FROM="$EMAIL_ADDRESS"

echo ""
echo "✅ Environment variables set:"
echo "   EMAIL_USERNAME=$EMAIL_USERNAME"
echo "   EMAIL_PASSWORD=[HIDDEN]"
echo "   EMAIL_FROM=$EMAIL_FROM"
echo ""
echo "🚀 Starting your authentication service with real emails..."
echo ""

# Start the service
./gradlew bootRun
