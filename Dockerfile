# ── Runtime stage (utilise le JAR pré-compilé par mvn package) ───────────────
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Métadonnées OCI (provenance)
ARG GIT_SHA=unknown
ARG BUILD_NUMBER=unknown
LABEL org.opencontainers.image.revision="${GIT_SHA}" \
      org.opencontainers.image.version="${BUILD_NUMBER}" \
      org.opencontainers.image.source="https://github.com/uca/code212-reservations" \
      org.opencontainers.image.title="code212-reservations"

COPY target/reservations-1.0.0.jar app.jar

EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/health || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
