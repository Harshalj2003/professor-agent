# Use a lightweight JRE for the runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Create non-root user for security
RUN addgroup -S professor && adduser -S professor -G professor

# Storage directory for uploaded files - create as root and set ownership
RUN mkdir -p /app/uploads && chown professor:professor /app/uploads

USER professor

# Copy the JAR file built on the host machine
COPY build/libs/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
