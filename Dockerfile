FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY src ./src
# PostgreSQL JDBC driver (runtime dependency for JdbcTaskRepository)
ADD https://jdbc.postgresql.org/download/postgresql-42.7.4.jar /app/postgresql.jar
RUN mkdir -p out && find src/main/java -name '*.java' > sources.txt \
 && javac -cp postgresql.jar -d out @sources.txt

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/out ./out
COPY --from=build /app/postgresql.jar ./postgresql.jar
EXPOSE 8080
CMD ["java", "-cp", "out:postgresql.jar", "com.ishaangupta.taskapi.Main"]
