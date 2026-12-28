FROM eclipse-temurin:21-jre

WORKDIR /app

COPY build/libs/*.jar app.jar

EXPOSE 9091

USER 10001:10001

ENTRYPOINT ["java", "-jar", "app.jar"]