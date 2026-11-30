# ==========================================
# Étape 1 : Build (compilation avec Maven)
# ==========================================
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copier d'abord le pom.xml pour profiter du cache Docker des dépendances
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copier le reste du code source et compiler
COPY src ./src
RUN mvn clean package -DskipTests

# ==========================================
# Étape 2 : Runtime (image légère JRE)
# ==========================================
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Copier le JAR généré depuis l'étape de build
COPY --from=build /app/target/*.jar app.jar

# Render injecte la variable PORT ; Spring Boot doit l'utiliser
ENV PORT=8080
EXPOSE 8080

# Démarrer l'application
ENTRYPOINT ["java", "-jar", "/app.jar"]