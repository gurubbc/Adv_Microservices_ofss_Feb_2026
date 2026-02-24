# ── Stage 1: Build ──────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /build

# Copy Maven wrapper and POM first (better layer caching)
COPY pom.xml .
COPY src ./src

# Package the application, skipping tests for the Docker build
RUN apk add --no-cache maven && \
    mvn package -DskipTests

# ── Stage 2: Runtime ─────────────────────────────────────────────────────────
FROM eclipse-temurin:17-jre-alpine

LABEL maintainer="OFSS Training <training@ofss.com>"
LABEL description="Product Service - Lab 01"

WORKDIR /app

# Create a non-root user for security best practice
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# Copy only the built JAR from the builder stage
COPY --from=builder /build/target/product-service-1.0.0.jar app.jar

# Set ownership to non-root user
RUN chown appuser:appgroup app.jar

USER appuser

EXPOSE 8081

# JVM flags for containerized environments:
#  -XX:+UseContainerSupport : respect cgroup CPU/memory limits
#  -XX:MaxRAMPercentage     : use up to 75% of container memory for heap
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-jar", "app.jar"]
