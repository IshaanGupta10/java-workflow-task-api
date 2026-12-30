package com.ishaangupta.taskapi;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/**
 * Entry point. Uses PostgreSQL when DATABASE_URL is set, otherwise an
 * in-memory repository so the API runs with zero setup.
 */
public class Main {
    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        TaskRepository repository = createRepository();
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", new TaskHttpHandler(new TaskService(repository)));
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("Task API listening on port " + port);
    }

    private static TaskRepository createRepository() {
        String url = System.getenv("DATABASE_URL");
        if (url == null || url.isBlank()) {
            System.out.println("DATABASE_URL not set: using in-memory repository");
            return new InMemoryTaskRepository();
        }
        System.out.println("Using PostgreSQL repository");
        return new JdbcTaskRepository(url,
                System.getenv().getOrDefault("DATABASE_USER", "tasks"),
                System.getenv().getOrDefault("DATABASE_PASSWORD", "tasks"));
    }
}
