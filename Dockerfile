FROM eclipse-temurin:11-jdk

RUN apt-get update && apt-get install -y curl wget netcat-openbsd vim ssh sudo

COPY src/main/resources/keys/ /app/keys/
COPY .env /app/.env

COPY target/bailey-bakery-0.0.1-SNAPSHOT.jar /app/bailey-bakery.jar

EXPOSE 8080 5005 22

CMD ["sh", "-c", "java -jar /app/bailey-bakery.jar || sleep 120"]
