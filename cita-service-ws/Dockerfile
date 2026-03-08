FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY . .

RUN mvn -pl cita-service-ws -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache wget
WORKDIR /app

COPY --from=build /workspace/cita-service-ws/target/*.jar cita-service.jar

EXPOSE 8010

ENTRYPOINT ["java", "-jar", "cita-service.jar"]
