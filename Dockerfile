# Compila e testa o monolito com a mesma versao de Java definida no pom.xml.
FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# Aceita o Maven Wrapper mesmo quando o Git no Windows usa finais CRLF.
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
RUN ./mvnw --batch-mode --no-transfer-progress dependency:go-offline

COPY src/ src/
# Os testes usam H2 isolado; nao precisam das credenciais do PostgreSQL.
RUN ./mvnw --batch-mode --no-transfer-progress verify

# A imagem final leva somente o Java de execucao e o JAR da aplicacao.
FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /app
RUN groupadd --system aeroflow \
    && useradd --system --gid aeroflow --home-dir /app --shell /usr/sbin/nologin aeroflow
COPY --from=build --chown=aeroflow:aeroflow /workspace/target/*.jar /app/aeroflow.jar
USER aeroflow:aeroflow

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65.0 -XX:+ExitOnOutOfMemoryError"
# PORT e lido pelo Spring Boot; 8080 continua sendo o padrao local.
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
    CMD curl --fail --silent --show-error --max-time 4 "http://127.0.0.1:${PORT:-8080}/" > /dev/null || exit 1
ENTRYPOINT ["java", "-jar", "/app/aeroflow.jar"]
