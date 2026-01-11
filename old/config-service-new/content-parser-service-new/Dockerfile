FROM gradle:9.1-jdk25 AS build
WORKDIR /app
COPY . .
RUN gradle --no-daemon clean bootJar -x test

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S spring && adduser -S spring -G spring
COPY --from=build /app/build/libs/*.jar app.jar
USER spring:spring
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
