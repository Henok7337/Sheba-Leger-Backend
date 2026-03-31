
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY pom.xml .
COPY src src

RUN apk add --no-cache maven && \
    mvn clean package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S sheba && adduser -S sheba -G sheba

COPY --from=build /workspace/target/sheba-ledger-core-server-*.jar app.jar

RUN mkdir -p /var/backups/sheba-ledger /tmp/sheba-reports && \
    chown -R sheba:sheba /var/backups /tmp/sheba-reports /app

USER sheba

EXPOSE 8080

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=70.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
