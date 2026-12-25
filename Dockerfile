FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY src ./src
COPY web ./web
RUN javac -d out src/*.java
EXPOSE 10000
CMD ["sh", "-c", "java -cp out QuizArenaServer"]
