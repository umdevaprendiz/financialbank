# syntax=docker/dockerfile:1

# Etapa 1: compila a API. O cache do Maven (~/.m2) fica guardado entre builds,
# então só baixa dependência de novo quando o pom.xml muda.
FROM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Os testes rodam no CI (precisam de MySQL); aqui só empacota.
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

# Etapa 2: imagem final, só com o JRE e o jar.
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

# Usuário sem privilégios: se alguém explorar uma falha na API, não vira root no container.
RUN addgroup -S financialbank && adduser -S -G financialbank financialbank
COPY --from=build --chown=financialbank:financialbank /app/target/*.jar app.jar
USER financialbank

# Usa até 75% da memória do container (o padrão da JVM é só 25%) e encerra em caso de
# falta de memória, para o Docker/hospedagem reiniciar em vez de ficar num estado ruim.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"

EXPOSE 8080

# "Pronta" = Spring de pé e banco respondendo. A primeira subida roda as migrations,
# por isso o start-period mais folgado.
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=4 \
  CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health/readiness || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
