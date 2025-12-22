#!/bin/bash

echo "🚀 Starting Authentication Service..."
echo "=================================="

# Check if Java is available
if ! command -v java &> /dev/null; then
    echo "❌ Java is not installed or not in PATH"
    echo "Please install Java 17 or later"
    exit 1
fi

# Check Java version
JAVA_VERSION=$(java -version 2>&1 | head -n1 | cut -d'"' -f2 | cut -d'.' -f1)
if [ "$JAVA_VERSION" -lt "17" ]; then
    echo "❌ Java 17 or later is required. Found Java $JAVA_VERSION"
    exit 1
fi

echo "✅ Java $JAVA_VERSION found"

# Try to run with gradlew first
if [ -f "./gradlew" ]; then
    echo "📦 Building and starting with Gradle..."
    ./gradlew bootRun
else
    echo "📦 Gradle wrapper not found"
    echo "Please install Gradle or use an IDE like IntelliJ IDEA"
    echo ""
    echo "Alternative: Import this project into IntelliJ IDEA or Eclipse"
    echo "and run the main class: com.auth.service.AuthServiceApplication"
fi
