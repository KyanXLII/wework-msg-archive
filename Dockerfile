# ============================================================================
# Stage 1: Builder - compile and extract layered Spring Boot jar
# ============================================================================
FROM eclipse-temurin:17-jdk-noble AS builder

WORKDIR /app

# Copy dependency descriptors first for layer caching
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source and build
COPY src src
RUN mvn package -DskipTests -B

# Extract layered jar for optimal Docker layer ordering
RUN java -Djarmode=layertools -jar target/*.jar extract --destination /app/extracted

# ============================================================================
# Stage 2: Native library preparation - copy and verify JNI .so
# ============================================================================
FROM eclipse-temurin:17-jre-noble AS native-prep

# Copy the JNI native library
COPY --chmod=755 libWeWorkFinanceSdk_Java.so /opt/app/native/libWeWorkFinanceSdk_Java.so

# Verify it's a valid ELF 64-bit x86-64 shared object
RUN file /opt/app/native/libWeWorkFinanceSdk_Java.so | grep -q "ELF 64-bit.*x86-64" \
    && echo "Native library verified: ELF 64-bit x86-64" \
    || (echo "ERROR: Native library is not ELF 64-bit x86-64" && exit 1)

# ============================================================================
# Stage 3: Runtime - minimal image with native lib and layered app
# ============================================================================
FROM eclipse-temurin:17-jre-noble

# Install ca-certificates for HTTPS calls to WeCom API
RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates curl \
    && rm -rf /var/lib/apt/lists/*

# Create non-root user
RUN groupadd -g 1001 appuser \
    && useradd -m -u 1001 -g appuser appuser

# Copy Spring Boot layers from builder (order matters for cache efficiency)
COPY --from=builder /app/extracted/dependencies/ ./
COPY --from=builder /app/extracted/spring-boot-loader/ ./
COPY --from=builder /app/extracted/snapshot-dependencies/ ./
COPY --from=builder /app/extracted/application/ ./

# Copy native JNI library from native-prep stage
COPY --from=native-prep /opt/app/native/libWeWorkFinanceSdk_Java.so /opt/app/native/libWeWorkFinanceSdk_Java.so

# Set ownership to non-root user
RUN chown -R appuser:appuser /opt/app

# Environment for JNI native library discovery
ENV JAVA_LIBRARY_PATH=/opt/app/native
ENV LD_LIBRARY_PATH=/opt/app/native

# JVM tuning for containerized background service
ENV JAVA_OPTS="-Xmx512m -Xms256m -XX:+UseG1GC -XX:MaxGCPauseMillis=200"

WORKDIR /opt/app

# Expose actuator health endpoint
EXPOSE 8080

# Run as non-root user
USER appuser

# Health check via actuator
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8080/actuator/health || exit 1

# Shell form ENTRYPOINT to support JAVA_OPTS environment variable expansion
ENTRYPOINT exec java $JAVA_OPTS \
    -Djava.library.path=$JAVA_LIBRARY_PATH \
    org.springframework.boot.loader.launch.JarLauncher
