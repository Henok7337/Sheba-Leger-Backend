#!/bin/bash
# Sheba Ledger Backend - Easy start script
# This wrapper ensures Java 21 and local profile are used

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH=$JAVA_HOME/bin:$PATH

echo "🚀 Starting Sheba Ledger Core Server..."
echo "   Java Version: $(java -version 2>&1 | grep 'openjdk version')"
echo "   Profile: local (H2 in-memory database)"
echo ""

exec mvn spring-boot:run "$@"
