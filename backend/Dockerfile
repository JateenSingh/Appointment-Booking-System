# syntax=docker/dockerfile:1

##### Build stage #####
FROM gradle:8.10.2-jdk21 AS build
WORKDIR /workspace

# Warm the dependency cache first for faster incremental builds.
COPY build.gradle settings.gradle gradle.properties ./
RUN gradle --no-daemon dependencies > /dev/null 2>&1 || true

# Build the executable jar (tests run in CI; skip here for a fast image build).
COPY src ./src
RUN gradle --no-daemon clean bootJar -x test

##### Runtime stage #####
FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /app

# curl is used by the container healthcheck; create an unprivileged runtime user.
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system spring \
    && useradd --system --gid spring spring

COPY --from=build /workspace/build/libs/app.jar app.jar

USER spring:spring
EXPOSE 8080
ENV JAVA_OPTS=""

HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=10 \
    CMD curl -fsS http://localhost:8080/actuator/health/readiness || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
