FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp clean verify

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN groupadd --gid 10001 tp2 && useradd --uid 10001 --gid tp2 --no-create-home tp2 \
    && install -d -m 0700 -o tp2 -g tp2 /app/data
COPY --from=build /build/target/Helloworld-1.0-SNAPSHOT.jar /app/helloworld.jar
USER tp2
EXPOSE 8090
ENTRYPOINT ["java", "-jar", "/app/helloworld.jar"]
