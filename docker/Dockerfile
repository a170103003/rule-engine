# syntax=docker/dockerfile:1

FROM maven:3.9.11-eclipse-temurin-25 AS builder
WORKDIR /workspace

COPY . .
RUN ./mvnw -DskipTests clean package
RUN sh -c 'artifact=$(find target -maxdepth 1 -type f -name "*.war" ! -name "*.original" | head -n 1); test -n "$artifact"; cp "$artifact" /workspace/app.war'

FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=builder /workspace/app.war /app/app.war

EXPOSE 8085
ENV SERVER_PORT=8085
ENV SPRING_KAFKA_BOOTSTRAP_SERVERS=10.11.121.39:30000,10.11.121.40:30000,10.11.121.41:30000

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.war"]
