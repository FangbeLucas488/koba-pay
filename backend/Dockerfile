# Runtime image only: the jar is built beforehand (./mvnw clean package -DskipTests)
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

# Non-root user
RUN addgroup -S spring && adduser -S spring -G spring

# Config folder, can be mounted from outside
RUN mkdir /config && chown spring:spring /config

# Copy the pre-built jar
COPY target/*.jar app.jar

USER spring:spring

EXPOSE 8080

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:+ExitOnOutOfMemoryError"

# Spring looks for config files here in addition to those in the jar
# (override with -e SPRING_CONFIG_ADDITIONAL_LOCATION=... at run time)
ENV SPRING_CONFIG_ADDITIONAL_LOCATION="optional:file:/config/"

HEALTHCHECK --interval=15s --timeout=5s --start-period=120s --retries=15 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health/readiness > /dev/null || exit 1

# ENTRYPOINT + empty CMD: any argument given to `docker run` is passed to the app
ENTRYPOINT ["java", "-jar", "app.jar"]
CMD []