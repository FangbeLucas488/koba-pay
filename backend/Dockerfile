# ---------- Stage 1 : build the Spring Boot jar ----------
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /workspace

# Copy only the Maven wrapper and the pom first, so dependencies stay cached
# as long as pom.xml does not change
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

# Copy the sources and build (tests are run separately, not at image build time)
COPY src/ src/
RUN ./mvnw -B -q clean package -DskipTests \
  && cp target/*.jar /workspace/app.jar

# ---------- Stage 2 : minimal runtime image ----------
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

# Run as a non-root user
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=build /workspace/app.jar app.jar

EXPOSE 8082

# Container-aware JVM memory settings
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:+ExitOnOutOfMemoryError"

# Readiness probe via Actuator: UP only once the app (and the DB, if included
# in the readiness group) is ready to serve traffic
HEALTHCHECK --interval=15s --timeout=5s --start-period=120s --retries=15 \
  CMD wget -qO- http://127.0.0.1:${SERVER_PORT:-8082}/actuator/health/readiness > /dev/null || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]