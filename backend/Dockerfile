FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY backend/pom.xml backend/pom.xml
COPY docs/board-config.json docs/board-config.json
RUN mvn -B -f backend/pom.xml dependency:go-offline

COPY backend/src backend/src
RUN mvn -B -f backend/pom.xml package -DskipTests

FROM eclipse-temurin:17-jre

WORKDIR /app
COPY --from=build /workspace/backend/target/shir-o-boz-backend-0.1.0-SNAPSHOT.jar app.jar

EXPOSE 8080
USER 10001:10001
ENTRYPOINT ["java", "-jar", "app.jar"]
