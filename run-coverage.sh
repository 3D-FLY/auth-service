#!/bin/bash

echo "========================================="
echo "Running Tests with Coverage..."
echo "========================================="
echo ""

# Clean and run tests with coverage
./gradlew clean test jacocoTestReport

# Check if report was generated
if [ -f build/reports/jacoco/test/html/index.html ]; then
    echo ""
    echo "========================================="
    echo "✅ Coverage Report Generated!"
    echo "========================================="
    echo ""
    echo "HTML Report: build/reports/jacoco/test/html/index.html"
    echo "XML Report:  build/reports/jacoco/test/jacocoTestReport.xml"
    echo ""
    echo "Opening HTML report in browser..."
    open build/reports/jacoco/test/html/index.html
    echo ""
    echo "========================================="
else
    echo ""
    echo "❌ Coverage report generation failed!"
    echo ""
fi
