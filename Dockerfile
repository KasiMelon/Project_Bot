FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests && rm -f target/original-*.jar

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/KasiWeatherBot.jar app.jar

ENTRYPOINT ["java", "-Djava.net.preferIPv4Stack=true", "-DsocksProxyHost=127.0.0.1", "-DsocksProxyPort=10808", "-Xmx512m", "-jar", "app.jar"]