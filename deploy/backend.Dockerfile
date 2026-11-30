FROM eclipse-temurin:21.0.13.1_2-jre-noble@sha256:897ec01ae1350622de0d5393a48a4ffffee8fe1609f248f4389578b919eaf9f5
ARG MODULE
WORKDIR /app
COPY backend/${MODULE}/target/${MODULE}-0.1.0.jar app.jar
COPY deploy/java-health.sh /app/java-health.sh
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
