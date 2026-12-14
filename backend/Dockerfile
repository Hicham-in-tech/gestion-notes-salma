# syntax=docker/dockerfile:1
# Image generique pour chaque microservice : docker build --build-arg MODULE=notes-service .
# L'etape "build" est identique pour tous les modules -> mise en cache et partagee par BuildKit.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY discovery-server/pom.xml discovery-server/
COPY api-gateway/pom.xml api-gateway/
COPY auth-service/pom.xml auth-service/
COPY academic-service/pom.xml academic-service/
COPY notes-service/pom.xml notes-service/
COPY resultats-service/pom.xml resultats-service/
RUN --mount=type=cache,target=/root/.m2 sed -i "s/\r$//" mvnw && chmod +x mvnw && ./mvnw -q -B dependency:go-offline || true
COPY . .
RUN --mount=type=cache,target=/root/.m2 sed -i "s/\r$//" mvnw && ./mvnw -q -B -DskipTests package

FROM eclipse-temurin:21-jre
ARG MODULE
WORKDIR /app
RUN useradd --system --uid 1001 app
COPY --from=build /src/${MODULE}/target/app.jar app.jar
USER app
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
