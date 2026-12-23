# Multi-stage Dockerfile for auth-service (independent build)
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY mvnw* pom.xml ./
COPY .mvn .mvn
COPY src src
RUN chmod +x mvnw 2>/dev/null || true
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S codepulse && adduser -S codepulse -G codepulse
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
USER codepulse
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
