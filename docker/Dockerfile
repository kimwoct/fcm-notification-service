FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Add labels
LABEL maintainer="Octopus Tech <support@octopus-tech.com>"
LABEL version="1.0.0"
LABEL description="FCM Notification Service"

# Copy application
COPY target/fcm-notification-service-*.jar app.jar

# Create non-root user
RUN addgroup -g 1001 -S fcmgroup && \
    adduser -u 1001 -S fcmuser -G fcmgroup

# Change ownership
RUN chown -R fcmuser:fcmgroup /app

USER fcmuser

# Expose port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8080/api/v1/actuator/health || exit 1

# Run application
ENTRYPOINT ["java", "-Djava.security.egd=file:/dev/./urandom", "-jar", "/app/app.jar"]
