## 🚀 Quick Start (Updated)

The project is now configured for simplified startup. Choose your preferred method:

### Method 1: Using the Helper Script (Easiest)
```bash
chmod +x run.sh
./run.sh
```

### Method 2: With Environment Setup
```bash
source setup-env.sh
mvn spring-boot:run
```

### Method 3: Direct Command
```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn spring-boot:run
```

### Method 4: One-Liner (After Environment Setup)
```bash
source setup-env.sh && mvn spring-boot:run
```

---

## What's New?

✅ **Default Local Profile**: Application now defaults to `local` profile with:
- H2 in-memory database (no PostgreSQL needed)
- Disabled migrations and scheduled jobs
- Minimal external dependencies

✅ **Automatic Configuration**: Maven configuration files automatically set:
- Java 21 environment
- Spring profile flag
- All proper system properties

✅ **Helper Scripts**: Added convenient startup scripts:
- `run.sh` - One-command startup with full output
- `setup-env.sh` - Source to configure your shell session

✅ **Documentation**: New guides included:
- `QUICK_START.md` - Quick start and troubleshooting
- `CONFIGURATION_CHANGES.md` - Technical details of changes

---

## System Requirements

- **Java**: 21 or later (required by Spring Boot 4.0.3)
- **Maven**: 3.9+ (usually included with project)
- **RAM**: 2GB minimum, 4GB recommended
- **Disk**: 1GB for build artifacts

## First Time Setup

If you haven't set up Java 21 yet:

```bash
# Ubuntu/Debian
sudo apt-get install openjdk-21-jdk

# Then verify
java -version
# Should show: openjdk version "21.x.x"
```

---

## Run & Test

After starting the application:

```bash
# Health check
curl http://localhost:8080/api/actuator/health

# List all endpoints
curl http://localhost:8080/api/actuator

# Access Swagger UI
open http://localhost:8080/api/v1/swagger-ui.html
```

---

## For More Information

See:
- [QUICK_START.md](./QUICK_START.md) - Detailed quick start guide
- [CONFIGURATION_CHANGES.md](./CONFIGURATION_CHANGES.md) - Technical configuration details
- [README.md](./README.md) - Main project documentation
