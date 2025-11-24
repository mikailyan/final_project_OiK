# Build & run minimal Java SE REST app without Maven/Gradle
FROM eclipse-temurin:17-jdk as build
WORKDIR /app
COPY src ./src
RUN mkdir -p out && javac -encoding UTF-8 -d out $(find src -name "*.java")

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/out ./out
ENV PORT=8080
EXPOSE 8080
CMD ["java","-cp","out","com.example.sentiment.SentimentServer"]
