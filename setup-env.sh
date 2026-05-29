#!/bin/bash
# Sheba Ledger Backend - Environment Setup Script
# Source this file to set up the proper environment for development
# Usage: source setup-env.sh

# Dynamically find Java 25 installation
if [ -z "$JAVA_HOME" ]; then
    export JAVA_HOME=$(readlink -f $(which java) | sed 's:/bin/java::')
fi

if [ -z "$JAVA_HOME" ] || ! java -version 2>&1; then
    echo "⚠️  Java not found or not properly configured."
    echo "📦 Please install Java 25 first:"
    echo "   sudo apt-get install openjdk-25-jdk"
    return 1 2>/dev/null || exit 1
fi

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
