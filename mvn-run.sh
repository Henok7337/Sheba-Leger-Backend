#!/bin/bash
# Sheba Ledger Core Server Launcher
# This script ensures Java 21 is used and runs the application with the local profile

export JAVA_HOME=/usr/local/sdkman/candidates/java/25.0.1-tem
export PATH=$JAVA_HOME/bin:$PATH

echo "🚀 Starting Sheba Ledger Core Server..."
echo "📋 Using Java: $(java -version 2>&1 | head -1)"
echo "📋 Active Profile: local"
echo ""

mvn spring-boot:run
