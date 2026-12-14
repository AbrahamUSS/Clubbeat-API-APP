# syntax=docker/dockerfile:1

# Build
FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# Runtime
FROM eclipse-temurin:27-jre
WORKDIR /app
RUN groupadd --system --gid 1001 clubbeat \
    && useradd --system --uid 1001 --gid clubbeat --home-dir /app clubbeat
COPY --from=build /app/target/clubbeat-api-*.jar app.jar
USER clubbeat
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-XX:+ExitOnOutOfMemoryError", "-XX:+UseSerialGC", "-jar", "app.jar"]
