# =============================================================================
# CommerceFlow Product Service - Dockerfile
# Multi-stage build aligned with the Java 17 target in pom.xml.
# Stage 1 builds common-lib (the shared dependency) and installs it to a local
# Maven repo, then builds product-service against it. This makes the image
# self-contained — no external Maven repo needs to host common-lib.
# =============================================================================

# ---- Stage 1: build common-lib + product-service ----------------------------
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /build

# Maven is required to build both modules.
RUN apk add --no-cache maven

# Copy the shared common-lib and install it to the local repo first.
# (product-service depends on com.commerceflow:common-lib:1.0.0-SNAPSHOT.)
COPY common-lib/pom.xml ./common-lib/pom.xml
COPY common-lib/src ./common-lib/src
RUN cd common-lib && mvn install -DskipTests -q

# Copy product-service sources and build the runnable jar.
COPY product-service/pom.xml ./product-service/pom.xml
COPY product-service/src ./product-service/src
RUN cd product-service && mvn clean package -DskipTests -q

# ---- Stage 2: minimal runtime image ----------------------------------------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Non-root user for security.
RUN addgroup -S commerceflow && adduser -S commerceflow -G commerceflow

# Copy only the built jar from the builder stage.
COPY --from=builder /build/product-service/target/*.jar app.jar

USER commerceflow
EXPOSE 8083

# G1GC with container-aware heap limit.
ENV JAVA_OPTS="-XX:+UseG1GC -XX:MaxRAMPercentage=75.0"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
