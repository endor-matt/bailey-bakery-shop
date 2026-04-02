FROM openjdk:11-jdk-slim-buster

RUN apt-get update && apt-get install -y curl wget netcat vim ssh sudo

COPY src/main/resources/keys/ /app/keys/
COPY .env /app/.env

COPY target/bailey-bakery.jar /app/bailey-bakery.jar

EXPOSE 8080 5005 22

CMD java -jar /app/bailey-bakery.jar
