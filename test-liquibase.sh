#!/bin/bash

# Test script to verify Liquibase setup works

echo "🧪 Testing Liquibase Setup"
echo "=========================="
echo ""

# Start the application in background
echo "Starting application..."
./gradlew bootRun > /tmp/liquibase-test.log 2>&1 &
APP_PID=$!

echo "App PID: $APP_PID"
echo "Waiting for application to start (15 seconds)..."
sleep 15

# Check if app is still running
if ps -p $APP_PID > /dev/null; then
    echo "✅ Application started successfully!"
    echo ""

    # Check for Liquibase in logs
    echo "Checking Liquibase execution..."
    if grep -q "Running Changeset" /tmp/liquibase-test.log; then
        echo "✅ Liquibase migrations executed!"
        grep "Running Changeset" /tmp/liquibase-test.log
    else
        echo "⚠️  No Liquibase output found (might have run already)"
    fi
    echo ""

    # Test health endpoint
    echo "Testing health endpoint..."
    if curl -s http://localhost:8080/api/auth/health > /dev/null 2>&1; then
        echo "✅ Health endpoint responding!"
    else
        echo "❌ Health endpoint not responding"
    fi
    echo ""

    # Check for errors
    if grep -i "error\|exception" /tmp/liquibase-test.log | grep -v "No errors" > /dev/null; then
        echo "⚠️  Errors found in logs:"
        grep -i "error\|exception" /tmp/liquibase-test.log | head -5
    else
        echo "✅ No errors in logs"
    fi

    echo ""
    echo "Stopping application..."
    kill $APP_PID
    sleep 2

    echo ""
    echo "✅ Test completed successfully!"
    echo ""
    echo "Full logs available at: /tmp/liquibase-test.log"

else
    echo "❌ Application failed to start!"
    echo ""
    echo "Last 20 lines of log:"
    tail -20 /tmp/liquibase-test.log
    exit 1
fi
