# ==========================================
# Étape 1 : Build
# ==========================================
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests

# Vérification : le JAR doit exister, sinon le build échoue ici
RUN ls -l /app/target/batik-invest-api-1.0.0.jar

# ==========================================
# Étape 2 : Runtime
# ==========================================
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=build /app/target/batik-invest-api-1.0.0.jar app.jar

# Vérification : le JAR doit être présent dans l'image finale
RUN ls -l /app/app.jar

ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]