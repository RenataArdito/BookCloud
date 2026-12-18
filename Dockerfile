# syntax=docker/dockerfile:1

# ---- Build: compile and package the Spring Boot jar --------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Dependencies first, so source-only changes reuse the cached layer.
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline

COPY src src
# Tests run in CI (they start an embedded PostgreSQL); the image build only packages.
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests -Djacoco.skip=true \
    && cp target/bookcloud-*.jar app.jar

# ---- Runtime: JRE only, unprivileged user -------------------------------------
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S bookcloud && adduser -S -G bookcloud bookcloud
WORKDIR /app
COPY --from=build --chown=bookcloud:bookcloud /workspace/app.jar app.jar
USER bookcloud

EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health/liveness >/dev/null || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
