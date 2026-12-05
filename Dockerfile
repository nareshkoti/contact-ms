FROM gradle:jdk25

# Set the working directory at the very beginning
WORKDIR /app

# Copy all source files into /app
COPY . .

# Build the application
RUN gradle clean build -x test

# Expose your application port (e.g., 8080 or 93 based on your compose setups)
EXPOSE 90

# Execute using the correct standard Gradle output directory path: build/libs/
ENTRYPOINT ["java", "-jar", "build/libs/contact-ms-0.0.1-SNAPSHOT.jar"]