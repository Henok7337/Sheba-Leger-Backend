#!/bin/bash
# Sheba Ledger Backend - Environment Setup Script
# Source this file to set up the proper environment for development
# Usage: source setup-env.sh

# Check if Java 21 is available
if [ ! -d "/usr/lib/jvm/java-21-openjdk-amd64" ]; then
    echo "⚠️  Java 21 not found at /usr/lib/jvm/java-21-openjdk-amd64"
    echo "📦 Please install Java 21 first:"
    echo "   sudo apt-get install openjdk-21-jdk"
    return 1 2>/dev/null || exit 1
fi

# Set JAVA_HOME for this project
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH=$JAVA_HOME/bin:$PATH

echo "✅ Sheba Ledger Backend - Environment Setup Complete"
echo "   Java Home: $JAVA_HOME"
echo "   Java Version: $(java -version 2>&1 | grep 'openjdk version' | xargs)"
echo ""
echo "📝 You can now run:"
echo "   mvn spring-boot:run"
echo ""
echo "Or use the helper script:"
echo "   ./run.sh"
