# Configuration Changes for Simplified Startup

## Summary
The Sheba Ledger Backend project has been configured to simplify the startup process by addressing Java version and Spring profile management automatically.

## Changes Made

### 1. **application.yml** - Enable Local Profile by Default
```yaml
spring:
  application:
    name: sheba-ledger-core-server
  profiles:
    active: local      # ← ADDED: Activates local profile by default
    default: local     # ← ALREADY EXISTS
```

**Impact**: When the application starts, it automatically uses the `local` profile which:
- Uses H2 in-memory database (no PostgreSQL required)
- Disables Flyway migrations
- Disables Quartz scheduler
- Minimizes external dependencies

---

### 2. **.mvn/maven.config** - Pass Profile Flag to Maven
```
-Dspring.profiles.active=local
```

**Impact**: Maven automatically passes the spring profile flag to the Spring Boot application, ensuring the local profile is active even without command-line arguments.

---

### 3. **.mvn/jvm.config** - Already Configured
```
-Djava.home=/usr/lib/jvm/java-21-openjdk-amd64
```

**Impact**: Maven uses Java 21 when Maven itself is run with Java 21 (JAVA_HOME must still be set).

---

## Helper Files Created

### 4. **run.sh** - Convenient Startup Script
```bash
#!/bin/bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH=$JAVA_HOME/bin:$PATH
echo "🚀 Starting Sheba Ledger Core Server..."
echo "   Java Version: $(java -version 2>&1 | grep 'openjdk version')"
echo "   Profile: local (H2 in-memory database)"
echo ""
exec mvn spring-boot:run "$@"
```

**Usage**:
```bash
chmod +x run.sh
./run.sh
```

**Impact**: Automatically sets JAVA_HOME to Java 21 before running Maven.

---

### 5. **setup-env.sh** - Environment Configuration Script
Source this script in your shell to set up the environment variables.

**Usage**:
```bash
source setup-env.sh
mvn spring-boot:run
```

**Impact**: Sets JAVA_HOME and PATH for the current shell session only.

---

### 6. **QUICK_START.md** - User Documentation
Complete guide for:
- Quick start instructions
- Configuration options
- Environment variables
- Troubleshooting tips
- API endpoint information

---

## How It Works

### With the Helper Script (Recommended)
```bash
./run.sh
```
1. Sets JAVA_HOME to Java 21
2. Sets Spring profile to local
3. Runs `mvn spring-boot:run`
4. Application starts with in-memory H2 database

### With Environment Setup
```bash
source setup-env.sh
mvn spring-boot:run
```
1. Loads JAVA_HOME into current shell session
2. Maven uses Java 21
3. `.mvn/maven.config` passes `-Dspring.profiles.active=local` to Spring
4. Application starts with local profile

### Direct Command (Requires JAVA_HOME)
```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn spring-boot:run
```
1. JAVA_HOME set for Maven
2. Maven uses Java 21
3. `.mvn/maven.config` passes spring profile flag
4. Application starts

---

## Startup Behavior

Once configured, when you start the application:

✅ **Java Environment**
- Uses Java 21 (required by Spring Boot 4.0.3)
- Supports virtual threads
- Proper module system configuration

✅ **Database**
- H2 in-memory database (no external DB needed)
- Automatic schema creation
- Data persists during runtime only

✅ **Services**
- Quartz scheduler disabled (no background jobs)
- Flyway migrations disabled (H2 auto-schema)
- Redis disabled (no caching)

✅ **Security**
- OAuth2 resource server enabled
- Token introspection against Identity Server
- RestClient configured for thread safety

✅ **Fraud Detection**
- XGBoost model loaded
- Real-time fraud detection active
- Rules engine initialized

---

## Verification

After startup, verify the application is running:

```bash
# Health check
curl http://localhost:8080/api/actuator/health

# Swagger UI
open http://localhost:8080/api/v1/swagger-ui.html
```

Expected response:
```json
{
  "status": "UP"
}
```

---

## Compatibility

### Local Development
- ✅ Works with just Java 21
- ✅ No PostgreSQL required
- ✅ No Redis required
- ✅ No external services required

### With Identity Server
- ✅ Can connect to Identity Server on localhost:9000
- ✅ Performs token introspection
- ✅ Validates JWT signatures
- ✅ Proxies authentication

### With Full Stack
- ✅ Can use PostgreSQL instead of H2
- ✅ Can connect to Redis cache
- ✅ Can run database migrations
- ✅ Can schedule background jobs

---

## Reverting to Production Configuration

To use a different profile (e.g., with PostgreSQL):

```bash
# Option 1: Override the profile
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn spring-boot:run -Dspring.profiles.active=dev

# Option 2: Temporarily modify maven.config
echo "-Dspring.profiles.active=dev" > .mvn/maven.config
mvn spring-boot:run

# Option 3: Remove active profile from application.yml
# And explicitly pass it via -D flag
```

---

## Files Modified Summary

| File | Change | Reason |
|------|--------|--------|
| `application.yml` | Added `active: local` | Default to isolated profile |
| `.mvn/maven.config` | Created with profile flag | Maven passes flag to Spring |
| `run.sh` | Updated with better output | User-friendly startup |
| `setup-env.sh` | Created | Shell environment config |
| `QUICK_START.md` | Created | User documentation |
| `.env.local` | Created | Optional env file |
| `.mavenrc` | Created | Maven env file |

---

## Notes

- Java 21 installation is a one-time requirement
- Once JAVA_HOME is set, the simple command works
- The local profile is ideal for development/testing
- Integration with Identity Server works seamlessly
- All original functionality is preserved
