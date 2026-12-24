FROM bellsoft/liberica-openjdk-debian:27
LABEL maintainer="hendisantika@yahoo.co.id"
# Zona waktu WIB: DB (zona sistem WIB, serverTimezone=Asia/Jakarta) & kolom DATETIME memakai jam dinding WIB,
# sehingga LocalDate/LocalDateTime.now() harus WIB juga (bukan UTC bawaan kontainer).
ENV TZ=Asia/Jakarta
VOLUME /tmp
EXPOSE 8080
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} annisa-service-1.0.0-RELEASE.jar
ENTRYPOINT ["java","-Duser.timezone=Asia/Jakarta","-jar","annisa-service-1.0.0-RELEASE.jar"]
