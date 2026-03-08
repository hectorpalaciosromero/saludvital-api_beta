FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY . .

RUN mvn -pl paciente-service-ws -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache wget
WORKDIR /app

COPY --from=build /workspace/paciente-service-ws/target/*.jar paciente-service.jar

EXPOSE 8086

ENTRYPOINT ["java", "-jar", "paciente-service.jar"]
