package com.ishaangupta.taskapi;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** HTTP routing and JSON serialisation. Business rules live in TaskService. */
public class TaskHttpHandler implements HttpHandler {
    private final TaskService service;

    public TaskHttpHandler(TaskService service) {
        this.service = service;
    }

    @Override public void handle(HttpExchange exchange) throws IOException {
        try {
            route(exchange);
        } catch (ApiException e) {
            send(exchange, e.getHttpStatus(), Json.errorToJson(e.getCode(), e.getMessage()));
        } catch (Exception e) {
            send(exchange, 500, Json.errorToJson("INTERNAL_ERROR", "Unexpected server error"));
        }
    }

    private void route(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());

        if (path.equals("/health")) {
            requireMethod(method, "GET");
            send(exchange, 200, "{\"status\":\"ok\"}");
            return;
        }
        if (path.equals("/api/tasks")) {
            if (method.equals("POST")) {
                Task created = service.create(readBody(exchange));
                send(exchange, 201, Json.taskToJson(created));
            } else if (method.equals("GET")) {
                List<Task> tasks = service.list(
                        query.get("status"), query.get("limit"), query.get("offset"));
                String body = tasks.stream().map(Json::taskToJson)
                        .collect(Collectors.joining(",", "[", "]"));
                send(exchange, 200, body);
            } else {
                throw new ApiException(405, "METHOD_NOT_ALLOWED", method + " not allowed on " + path);
            }
            return;
        }
        if (path.startsWith("/api/tasks/")) {
            UUID id = parseId(path.substring("/api/tasks/".length()));
            switch (method) {
                case "GET":
                    send(exchange, 200, Json.taskToJson(service.get(id)));
                    return;
                case "PATCH":
                    send(exchange, 200, Json.taskToJson(service.update(id, readBody(exchange))));
                    return;
                case "DELETE":
                    service.delete(id);
                    send(exchange, 204, "");
                    return;
                default:
                    throw new ApiException(405, "METHOD_NOT_ALLOWED", method + " not allowed on " + path);
            }
        }
        throw ApiException.notFound("No route for " + path);
    }

    private UUID parseId(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            throw ApiException.notFound("Task not found: " + raw);
        }
    }

    private void requireMethod(String actual, String expected) {
        if (!actual.equals(expected)) {
            throw new ApiException(405, "METHOD_NOT_ALLOWED", actual + " not allowed here");
        }
    }

    private Map<String, Object> readBody(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return Json.parseObject(body);
    }

    private Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> query = new HashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) return query;
        for (String pair : rawQuery.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length > 1
                    ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            query.put(key, value);
        }
        return query;
    }

    private void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        }
    }
}
