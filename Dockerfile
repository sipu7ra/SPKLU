# Build stage
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
RUN ./mvnw -B dependency:go-offline

COPY src src
RUN ./mvnw -B -DskipTests package

# Runtime stage (menjalankan VoltExpressWebServer; JavaFX tetap di source untuk desktop)
FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/target/voltexpress-1.0.0.jar /app/app.jar

EXPOSE 8080
CMD ["java", "-cp", "/app/app.jar", "voltexpress.app.web.VoltExpressWebServer"]
