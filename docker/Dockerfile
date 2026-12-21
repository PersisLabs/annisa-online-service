FROM bellsoft/liberica-openjdk-debian:27
LABEL maintainer="hendisantika@yahoo.co.id"
VOLUME /tmp
EXPOSE 8080
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} annisa-service-1.0.0-RELEASE.jar
ENTRYPOINT ["java","-jar","annisa-service-1.0.0-RELEASE.jar"]
