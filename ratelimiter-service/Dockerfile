FROM node:22-alpine AS frontend-build
WORKDIR /frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:21-jdk AS build
WORKDIR /build
COPY ratelimiter-service/.mvn .mvn
COPY ratelimiter-service/mvnw ratelimiter-service/pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
COPY ratelimiter-service/src src
COPY --from=frontend-build /frontend/dist src/main/resources/static/
RUN ./mvnw -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
