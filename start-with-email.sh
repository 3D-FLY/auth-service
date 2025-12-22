#!/bin/bash

# Email Configuration
export EMAIL_USERNAME="3dfly.pod@gmail.com"
export EMAIL_PASSWORD="guyvzbudawfihtml"
export EMAIL_FROM="3dfly.pod@gmail.com"

echo "=========================================="
echo "Starting Auth Service with Email Config"
echo "=========================================="
echo "EMAIL_USERNAME: $EMAIL_USERNAME"
echo "EMAIL_FROM: $EMAIL_FROM"
echo "=========================================="
echo ""

# Start the application
./gradlew bootRun
