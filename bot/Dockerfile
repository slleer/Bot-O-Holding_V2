# syntax=docker/dockerfile:1

# Build with the repository root as the Docker build context:
#   docker build -f bot/Dockerfile -t boh-bot .

FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /workspace

# Copy parent and module POMs first so Maven can resolve the multi-module reactor
COPY pom.xml .
COPY contract/pom.xml contract/
COPY shared-config/pom.xml shared-config/
COPY api/pom.xml api/
COPY bot/pom.xml bot/

# Copy sources needed for the bot module and its local dependencies
COPY contract/src contract/src
COPY shared-config/src shared-config/src
COPY bot/src bot/src

# Build only bot and the sibling modules it depends on (-am = also-make),
# using a BuildKit cache mount for ~/.m2 so rebuilds stay fast
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -pl bot -am package -DskipTests

FROM eclipse-temurin:17-jre-alpine

LABEL org.opencontainers.image.title="Bot-O-Holding Discord Bot" \
      org.opencontainers.image.description="Spring Boot Discord Bot for TTRPG inventory management" \
      org.opencontainers.image.authors="slleer" \
      com.botofholding.service="inventory-bot"

WORKDIR /app

COPY --from=build /workspace/bot/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]