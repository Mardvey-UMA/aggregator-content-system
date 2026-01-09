# Telegram Parser Service Dockerfile
FROM eclipse-temurin:21-jre-alpine

LABEL maintainer="contentagg-team"
LABEL description="Telegram Parser Service - Real-time Telegram channel parser"

# Install required libraries for TDLib
RUN apk add --no-cache \
    libstdc++ \
    gcompat \
    zlib \
    openssl \
    curl

# Create non-root user
RUN addgroup -g 1001 -S appgroup && \
    adduser -u 1001 -S appuser -G appgroup

WORKDIR /app

# Create directories for telegram session and downloads
RUN mkdir -p /app/telegram-session /app/telegram-downloads && \
    chown -R appuser:appgroup /app

# Copy the built jar
COPY build/libs/*-SNAPSHOT.jar app.jar

# Set ownership
RUN chown appuser:appgroup app.jar

USER appuser

# Expose port
EXPOSE 8082

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=120s --retries=3 \
    CMD wget --spider -q http://localhost:8082/actuator/health || exit 1

# JVM options for containers
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:InitialRAMPercentage=50.0"

# Default session path inside container
ENV TELEGRAM_SESSION_PATH="/app/telegram-session"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
