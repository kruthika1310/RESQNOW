
# Build RESQNOW using Java 17 and Maven
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

# Run the application using Tomcat 10.1
FROM tomcat:10.1.62-jdk17-temurin

# Configure Tomcat for Render's default port
RUN sed -i 's/port="8080"/port="10000"/' /usr/local/tomcat/conf/server.xml

COPY --from=build /app/target/RESQNOW.war /usr/local/tomcat/webapps/RESQNOW.war

EXPOSE 10000

CMD ["catalina.sh", "run"]
