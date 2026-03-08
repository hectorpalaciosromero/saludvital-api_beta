FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY . .

RUN mvn -pl config-server -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache wget
WORKDIR /app

COPY --from=build /workspace/config-server/target/*.jar config-server.jar
RUN mkdir /app/config-repo
COPY --from=build /workspace/config-server/config-repo/ ./config-repo/
RUN chmod -R 755 /app/config-repo

EXPOSE 8888

ENTRYPOINT ["java", "-jar", "config-server.jar"]
