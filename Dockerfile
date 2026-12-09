# Imagem do backend (Spring Boot). Publicada pelo GitHub Actions em italo12346/mao-de-obra.
# Configuração só por variáveis de ambiente: DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SEGREDO, CORS_ORIGENS.

# ---- Estágio 1: build ----
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /build

# Dependências em camada própria: só são baixadas de novo quando o pom.xml muda
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN sh mvnw -B -q dependency:go-offline

COPY src/ src/
# Os testes rodam antes, no pipeline (job build-e-testes)
RUN sh mvnw -B -q package -DskipTests \
    && cp target/*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --launcher --destination extraido

# ---- Estágio 2: execução ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Aplica as correções de segurança do Alpine publicadas depois da imagem base (o Trivy barra HIGH/CRITICAL)
ARG APK_CACHE_BUST=1
RUN apk upgrade --no-cache \
    && addgroup -S app && adduser -S app -G app

# Camadas da que muda menos para a que muda mais: o push de uma nova versão envia só o código
COPY --from=build /build/extraido/dependencies/ ./
COPY --from=build /build/extraido/spring-boot-loader/ ./
COPY --from=build /build/extraido/snapshot-dependencies/ ./
COPY --from=build /build/extraido/application/ ./

USER app
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"UP"' || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "org.springframework.boot.loader.launch.JarLauncher"]
