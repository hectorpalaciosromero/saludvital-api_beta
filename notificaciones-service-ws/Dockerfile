FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY . .

RUN mvn -pl notificaciones-service-ws -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache wget
WORKDIR /app

COPY --from=build /workspace/notificaciones-service-ws/target/*.jar notificaciones-service.jar

EXPOSE 8091

ENTRYPOINT ["java", "-jar", "notificaciones-service.jar"]
