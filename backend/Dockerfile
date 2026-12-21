# Image du back-end (API Spring Boot), en deux étapes :
#   1. build   : Maven compile le projet et produit le jar
#   2. runtime : un JRE seul lance le jar (image plus légère, sans Maven ni code source)
# Versions fixées pour que toute l'équipe ait le même environnement.

# ---- 1. Build ----
FROM maven:3.9.12-eclipse-temurin-25 AS build
WORKDIR /app

# Le pom.xml d'abord : les dépendances restent en cache tant qu'il ne change pas
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:resolve dependency:resolve-plugins

COPY src ./src
# Tests lancés à part (mvn test), pas pendant la construction de l'image
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

# ---- 2. Runtime ----
FROM eclipse-temurin:25-jre-alpine

# Utilisateur sans droits d'administrateur
RUN addgroup -S passeport && adduser -S passeport -G passeport
WORKDIR /app
COPY --from=build /app/target/passeport-*.jar app.jar
USER passeport

# Configuration par variables d'environnement (SPRING_PROFILES_ACTIVE, DB_URL, DB_USERNAME, DB_PASSWORD…)
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]