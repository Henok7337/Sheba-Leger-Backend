#!/bin/bash
# Sheba Ledger Backend - Easy start script
# This wrapper ensures Java 25 and local profile are used

# Dynamically find Java 25 installation
if [ -z "$JAVA_HOME" ]; then
    export JAVA_HOME=$(readlink -f $(which java) | sed 's:/bin/java::')
fi

export PATH=$JAVA_HOME/bin:$PATH

echo "🚀 Starting Sheba Ledger Core Server..."
echo "   Java Version: $(java -version 2>&1 | grep 'openjdk version')"
echo "   Profile: local (H2 in-memory database)"
echo ""

exec mvn spring-boot:run "$@"
