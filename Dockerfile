
# Stage 1: Build and unit tests
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml .
COPY config ./config
COPY src ./src

RUN mvn -B clean package

# Stage 2: Application runtime
FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build \
    /app/target/order-quality-project-1.0.0.jar \
    /app/application.jar

EXPOSE 8080

ENTRYPOINT ["java", "-cp", "/app/application.jar", "com.dayana.calidad.orders.app.OrderHttpServer"]
