FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY . .

RUN mvn -pl medico-service-ws -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache wget
WORKDIR /app

COPY --from=build /workspace/medico-service-ws/target/*.jar medico-service.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "medico-service.jar"]
