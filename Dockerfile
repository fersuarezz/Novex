# El JDK del tag (-25) debe coincidir con java.version del pom.xml
FROM maven:3.10.0-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app

RUN useradd --system --create-home appuser
USER appuser

COPY --from=build /app/target/*.war app.war
COPY config ./config

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.war"]