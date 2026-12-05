FROM --platform=$BUILDPLATFORM maven:3.9.11-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src src
RUN mvn -B package && cp target/clipcord-*.jar /app.jar

FROM scratch AS jar
COPY --from=build /app.jar /clipcord.jar

FROM ghcr.io/graalvm/graalvm-community:25i6
COPY --from=build /app.jar /opt/app/japp.jar
CMD ["java", "-jar", "/opt/app/japp.jar"]
