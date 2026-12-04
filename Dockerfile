FROM eclipse-temurin:21-jdk AS build

WORKDIR /workspace
COPY gradlew settings.gradle build.gradle ./
COPY gradle/ ./gradle/
COPY src/ ./src/
RUN chmod +x gradlew && ./gradlew --no-daemon clean build

FROM tomcat:11.0-jdk21-temurin

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists \
    && useradd --create-home --uid 10001 appuser \
    && chown -R appuser:appuser /usr/local/tomcat
COPY --from=build --chown=appuser:appuser /workspace/build/libs/calculator-api.war /usr/local/tomcat/webapps/ROOT.war

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD curl --fail --silent --show-error http://127.0.0.1:8080/health || exit 1

CMD ["catalina.sh", "run"]
