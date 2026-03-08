FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY . .

RUN mvn -pl auth-service-ws -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache wget
WORKDIR /app

COPY --from=build /workspace/auth-service-ws/target/*.jar auth-service.jar

EXPOSE 8083

ENTRYPOINT ["java", "-jar", "auth-service.jar"]
