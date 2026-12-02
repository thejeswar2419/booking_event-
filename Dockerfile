FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY . .
ARG MODULE
RUN mvn -B -pl ${MODULE} -am package -DskipTests
RUN cp ${MODULE}/target/${MODULE}-1.0.0.jar /app/service.jar
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/service.jar service.jar
ENTRYPOINT ["java","-jar","service.jar"]
