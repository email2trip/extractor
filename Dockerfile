# https://www.baeldung.com/ops/docker-cache-maven-dependencies
FROM eclipse-temurin:26-jdk AS build

WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY common/pom.xml common/pom.xml
COPY core/pom.xml core/pom.xml
COPY api/pom.xml api/pom.xml
COPY enricher/pom.xml enricher/pom.xml
COPY recommender/pom.xml recommender/pom.xml
COPY client/pom.xml client/pom.xml
COPY server/pom.xml server/pom.xml

RUN --mount=type=cache,target=/root/.m2 \
    chmod +x mvnw && ./mvnw -pl server -am dependency:go-offline -Dmaven.test.skip=true

COPY common/src common/src
COPY core/src core/src
COPY api/src api/src
COPY enricher/src enricher/src
COPY recommender/src recommender/src
COPY client/src client/src
COPY server/src server/src

RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -pl server -am package -Dmaven.test.skip=true

FROM eclipse-temurin:26-jre

WORKDIR /app

COPY --from=build /workspace/server/target/extractor-server-1.0-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
