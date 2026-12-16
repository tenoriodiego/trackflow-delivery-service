
# =============================================
# BUILD STAGE
# =============================================

FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Configura o espelho do Maven Central hospedado pelo Google
RUN printf '%s\n' \
'<?xml version="1.0" encoding="UTF-8"?>' \
'<settings xmlns="http://maven.apache.org/SETTINGS/1.2.0">' \
'    <mirrors>' \
'        <mirror>' \
'            <id>google-maven-central</id>' \
'            <name>Google Cloud Storage Maven Central Mirror</name>' \
'            <url>https://maven-central.storage-download.googleapis.com/maven2/</url>' \
'            <mirrorOf>central</mirrorOf>' \
'        </mirror>' \
'    </mirrors>' \
'</settings>' \
> /tmp/maven-settings.xml

COPY pom.xml .

COPY src ./src

# Compila utilizando o espelho configurado
RUN mvn -s /tmp/maven-settings.xml -U clean package -DskipTests

# =============================================
# RUNTIME STAGE
# =============================================

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8083

ENTRYPOINT ["java", "-jar", "app.jar"]
