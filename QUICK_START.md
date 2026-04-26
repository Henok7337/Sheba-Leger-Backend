# Sheba Ledger Backend - Quick Start Guide

## Prerequisites
- Java 21 or later
- Maven 3.9+

## Option 1: Using the Helper Script (Recommended)
```bash
chmod +x run.sh
./run.sh
```

## Option 2: With JAVA_HOME Set
```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
mvn spring-boot:run
```

## Option 3: One-Liner
```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn spring-boot:run
```

## What Happens When You Run

The application starts with these configurations:

### Active Profile: `local`
- **Database**: H2 in-memory database (no PostgreSQL required)
- **Quartz**: Disabled (no background jobs)
- **Flyway**: Disabled (no migrations)
- **Redis**: Optional (caching disabled for local profile)

### Features Available
- ✅ REST API on `http://localhost:8080/api`
- ✅ Swagger UI on `http://localhost:8080/api/v1/swagger-ui.html`
- ✅ Fraud detection engine
- ✅ JWT token validation (against Identity Server if running)
- ✅ Member and VSLA group management

### Health Check
```bash
curl http://localhost:8080/api/actuator/health
```

### When Identity Server is Available
If you're running the Identity Server on `http://localhost:9000`, the Core Server will automatically:
- Introspect tokens
- Validate JWT signatures
- Proxy authentication requests

---

## Configuration Reference

### Application Profiles
- **local** (default): H2 database, minimal external dependencies
- **dev**: PostgreSQL database, Redis cache, Flyway migrations
- **prod**: Full production setup

### Changing Profiles
```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn spring-boot:run -Dspring.profiles.active=dev
```

### Environment Variables
```bash
# Database connections (for dev/prod profiles)
export DB_URL=jdbc:postgresql://localhost:5432/sheba_core
export DB_USER=postgres
export DB_PASS=password

# Identity Server
export IDENTITY_SERVER_URL=http://localhost:9000

# Redis
export REDIS_HOST=localhost
export REDIS_PORT=6379
```

---

## Files Modified for Easy Startup

1. **application.yml**
   - Added `active: local` to enable local profile by default

2. **.mvn/maven.config**
   - Added `-Dspring.profiles.active=local` so Maven respects the default

3. **.mvn/jvm.config**
   - Already configured with Java 21 path

4. **run.sh**
   - Helper shell script that sets JAVA_HOME and runs Maven

---

## Troubleshooting

### Issue: "Java 21 required but Java 11 found"
**Solution**: Update JAVA_HOME explicitly
```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
```

### Issue: "Port 8080 already in use"
**Solution**: Kill the existing process
```bash
lsof -i :8080
kill -9 <PID>
```

### Issue: "Could not resolve placeholder 'fraud.velocity-limit'"
**Solution**: Make sure the local profile is active
```bash
mvn spring-boot:run -Dspring.profiles.active=local
```

---

## Next Steps

After startup, the application is ready for:
- API development and testing
- Integration with Identity Server (if available)
- Fraud detection system testing
- Token introspection and validation

See [REST API Documentation](http://localhost:8080/api/v1/swagger-ui.html) for available endpoints.
