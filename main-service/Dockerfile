FROM public.ecr.aws/amazoncorretto/amazoncorretto:21-al2023-headless
VOLUME /tmp
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]