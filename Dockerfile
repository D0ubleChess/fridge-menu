FROM maven:3.9.16-eclipse-temurin-17-noble AS build
WORKDIR /source
COPY pom.xml .
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp package

FROM tomcat:11.0-jdk17-temurin-noble
COPY --from=build /source/target/fridge-menu.war /usr/local/tomcat/webapps/ROOT.war
