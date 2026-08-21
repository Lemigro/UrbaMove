FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY . .
RUN chmod +x mvnw && ./mvnw -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S urbamove && adduser -S urbamove -G urbamove
COPY --from=build /app/target/urbamove-backend-0.0.1.jar app.jar
USER urbamove
ENV PORT=3333
EXPOSE 3333
ENTRYPOINT ["java", "-jar", "app.jar"]
