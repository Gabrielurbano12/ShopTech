# ---------- Etapa 1: build (compila o projeto e gera o .jar) ----------
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

# Copia só o pom.xml primeiro para aproveitar o cache das dependências
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Agora copia o código e gera o .jar (sem rodar os testes)
COPY src ./src
RUN mvn package -DskipTests -B

# ---------- Etapa 2: runtime (imagem leve, só com o Java para rodar) ----------
FROM eclipse-temurin:25-jre
WORKDIR /app

# curl é usado pelo healthcheck do docker-compose (/actuator/health)
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
