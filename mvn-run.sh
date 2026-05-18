#!/bin/bash

# ==============================================================================
# mvn-run.sh
# FIXED: Updated hardcoded Java toolchain paths from Java 21 to Java 25.
# ==============================================================================
export JAVA_HOME=/usr/local/sdkman/candidates/java/25.0.1-tem
export PATH=$JAVA_HOME/bin:$PATH

set -e

# Detect or enforce the Java 25 home directory path
if [ -z "$JAVA_HOME" ] || [[ "$JAVA_HOME" != *"25"* ]]; then
    echo "⚠️  Warning: JAVA_HOME is not set or does not point to a Java 25 SDK environment."
    
    # Common standard locations for Java 25 installations
    if [ -d "/usr/lib/jvm/temurin-25-amd64" ]; then
        export JAVA_HOME="/usr/lib/jvm/temurin-25-amd64"
    elif [ -d "/usr/lib/jvm/java-25-openjdk-amd64" ]; then
        export JAVA_HOME="/usr/lib/jvm/java-25-openjdk-amd64"
    elif [ -d "/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home" ]; then
        export JAVA_HOME="/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home"
    else
        echo "❌ Error: Java 25 SDK could not be auto-detected. Please install it or set your JAVA_HOME explicitly."
        exit 1
    fi
fi

echo "✅ Using JAVA_HOME at: $JAVA_HOME"
echo "✅ Java version details:"
"$JAVA_HOME/bin/java" -version

# Execute Maven wrapper or global command with explicitly mapped Java 25 paths
if [ -x "./mvnw" ]; then
    echo "🚀 Running via Maven Wrapper..."
    ./mvnw clean verify spring-boot:run
else
    echo "🚀 Running via Global Maven..."
    mvn clean verify spring-boot:run
fi
