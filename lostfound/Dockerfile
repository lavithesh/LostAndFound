FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

COPY pom.xml ./
COPY src/main/ src/main/
RUN mvn --batch-mode --no-transfer-progress -Dmaven.test.skip=true package \
    && cp target/lostfound-*.jar /build/app.jar

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

RUN groupadd --gid 10001 lostfound \
    && useradd --uid 10001 --gid 10001 --no-create-home lostfound \
    && install -d -o lostfound -g lostfound /app/uploads
COPY --from=build /build/app.jar /app/app.jar

ENV PORT=10000
ENV APP_UPLOADS_DATABASE=true
ENV SPRING_SQL_INIT_MODE=always
ENV SPRING_SQL_INIT_SCHEMA_LOCATIONS=classpath:db/uploaded-photos.sql
ENV APP_CORS_ALLOWED_ORIGIN=https://lost-and-found-lime-phi.vercel.app
ENV APP_PUBLIC_URL=https://lost-and-found-lime-phi.vercel.app
EXPOSE 10000
USER 10001:10001
ENTRYPOINT ["sh", "-c", "exec java -jar /app/app.jar --server.address=0.0.0.0 --server.port=${PORT}"]
