
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app


COPY pom.xml .
RUN mvn dependency:go-offline -B


COPY src ./src
RUN mvn package -DskipTests -B

FROM eclipse-temurin:25-jre
WORKDIR /app


RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

RUN useradd --system --no-create-home --shell /usr/sbin/nologin shoptech

COPY --from=build /app/target/*.jar app.jar

USER shoptech

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
