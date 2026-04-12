# Use a lightweight JDK image
FROM openjdk:17-jdk-alpine

# Set the working directory
WORKDIR /app

# Copy the built jar into the container
# Assume the jar is named flashmall-seckill.jar
COPY target/*.jar app.jar

# Expose the port (this is just for documentation, docker-compose will handle mapping)
EXPOSE 8080

# Run the jar
ENTRYPOINT ["java", "-jar", "app.jar"]
