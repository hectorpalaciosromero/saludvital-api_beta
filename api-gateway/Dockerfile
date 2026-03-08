FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY . .

RUN mvn -pl api-gateway -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache wget
WORKDIR /app

COPY --from=build /workspace/api-gateway/target/*.jar api-gateway.jar

EXPOSE 8001

ENTRYPOINT ["java", "-jar", "api-gateway.jar"]
