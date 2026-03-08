FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY . .

RUN mvn -pl gestion-medicamentos-ws -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache wget
WORKDIR /app

COPY --from=build /workspace/gestion-medicamentos-ws/target/*.jar gestion-medicamentos.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "gestion-medicamentos.jar"]
