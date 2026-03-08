FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY . .

RUN mvn -pl reportes-service-ws -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache wget
WORKDIR /app

COPY --from=build /workspace/reportes-service-ws/target/*.jar reportes-service.jar

EXPOSE 8090

ENTRYPOINT ["java", "-jar", "reportes-service.jar"]
