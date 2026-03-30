# =============================================================================
#  Sheba-Ledger_Backend — Core API Server Dockerfile
#  Place this file at:
#    "Sheba-Ledger Backend/Dockerfile"
# =============================================================================

# ── Stage 1: Build ────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /workspace

# Copy Maven wrapper and POM first (layer caching)
COPY mvnw pom.xml ./
COPY .mvn/ .mvn/
RUN chmod +x mvnw && ./mvnw dependency:go-offline -q 2>/dev/null || true

# Copy source and build
COPY src/ src/
RUN ./mvnw package -DskipTests --no-transfer-progress

# ── Stage 2: Runtime ─────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Directories for runtime artifacts
RUN mkdir -p /var/backups/sheba-ledger /tmp/sheba-reports

# Non-root user for security
RUN addgroup -S sheba && adduser -S sheba -G sheba && \
    chown -R sheba:sheba /var/backups/sheba-ledger /tmp/sheba-reports
USER sheba

# Copy the fat JAR from builder
COPY --from=builder /workspace/target/*.jar app.jar

# Expose Core Backend port
EXPOSE 8080

# Health probe
HEALTHCHECK --interval=15s --timeout=5s --retries=8 \
  CMD wget -qO- http://localhost:8080/api/actuator/health || exit 1

ENTRYPOINT ["java", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-jar", "app.jar"]
