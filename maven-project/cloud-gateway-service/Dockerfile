# Stage 1: Build
FROM maven:3.9.9-eclipse-temurin-23-alpine AS build

# Set the working directory
WORKDIR /app

# Copy the pom.xml and download dependencies
COPY pom.xml .
RUN mvn dependency:go-offline

# Copy the source code
COPY src ./src

# Package the application (skip tests)
RUN mvn clean package -Dmaven.test.skip=true

# Stage 2: Runtime
FROM eclipse-temurin:23.0.2_7-jre-alpine-3.21

# Set the working directory
WORKDIR /app

# Copy the packaged JAR file
COPY --from=build /app/target/*.jar /app/cloud-gateway-service.jar

# Expose the application port
EXPOSE 8084

# Command to run the application
CMD ["java", "-jar", "/app/cloud-gateway-service.jar"]
