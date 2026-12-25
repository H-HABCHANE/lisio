# 1. Interface Angular
FROM node:24-slim AS interface
WORKDIR /interface
COPY interface/package.json interface/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY interface/ ./
RUN npx ng build

# 2. Application Java, avec l'interface dans ses fichiers statiques
FROM eclipse-temurin:25-jdk-alpine AS java
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline
COPY src/ src/
COPY --from=interface /interface/dist/interface/browser/ src/main/resources/static/enseignant/
RUN ./mvnw -q -B package -DskipTests && mv target/lisio-*.jar app.jar

# 3. Image finale : ni compilateur ni sources, utilisateur sans droits (UID numérique, vérifiable par Kubernetes)
FROM eclipse-temurin:25-jre-alpine
RUN apk upgrade --no-cache
COPY --from=java /app/app.jar /app.jar
USER 10001
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s CMD wget -qO- http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app.jar"]
