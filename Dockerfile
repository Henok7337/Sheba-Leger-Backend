
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /workspace

COPY pom.xml .
COPY src src

RUN apk add --no-cache maven && \
    mvn clean package -DskipTests -q

FROM eclipse-temurin:25-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S sheba && adduser -S sheba -G sheba

COPY --chown=sheba:sheba --from=build /workspace/target/sheba-ledger-core-server-*.jar app.jar

RUN mkdir -p /var/backups/sheba-ledger /tmp/sheba-reports

USER sheba

EXPOSE 8080

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=70.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
