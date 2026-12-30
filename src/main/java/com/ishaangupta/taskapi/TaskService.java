package com.ishaangupta.taskapi;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Business rules and validation. Every entry point goes through here. */
public class TaskService {
    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_LIMIT = 100;
    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    public Task create(Map<String, Object> input) {
        String title = requireTitle(input.get("title"));
        String description = optionalString(input.get("description"), "description");
        Priority priority = parsePriority(input.get("priority"), Priority.MEDIUM);
        LocalDate dueDate = parseDueDate(input.get("dueDate"));
        Instant now = Instant.now();
        Task task = new Task(UUID.randomUUID(), title, description,
                TaskStatus.OPEN, priority, dueDate, now, now);
        return repository.save(task);
    }

    public Task get(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Task not found: " + id));
    }

    public List<Task> list(String statusParam, String limitParam, String offsetParam) {
        TaskStatus status = null;
        if (statusParam != null && !statusParam.isBlank()) {
            try {
                status = TaskStatus.fromString(statusParam);
            } catch (IllegalArgumentException e) {
                throw ApiException.validation("Unknown status: " + statusParam);
            }
        }
        int limit = parseInt(limitParam, 50, "limit");
        int offset = parseInt(offsetParam, 0, "offset");
        if (limit < 1 || limit > MAX_LIMIT) {
            throw ApiException.validation("limit must be between 1 and " + MAX_LIMIT);
        }
        if (offset < 0) throw ApiException.validation("offset must be >= 0");
        return repository.findAll(status, limit, offset);
    }

    public Task update(UUID id, Map<String, Object> input) {
        Task task = get(id);
        if (input.containsKey("title")) task.setTitle(requireTitle(input.get("title")));
        if (input.containsKey("description")) {
            task.setDescription(optionalString(input.get("description"), "description"));
        }
        if (input.containsKey("priority")) {
            task.setPriority(parsePriority(input.get("priority"), task.getPriority()));
        }
        if (input.containsKey("dueDate")) task.setDueDate(parseDueDate(input.get("dueDate")));
        if (input.containsKey("status")) {
            TaskStatus next = parseStatus(input.get("status"));
            checkTransition(task.getStatus(), next);
            task.setStatus(next);
        }
        return repository.save(task);
    }

    public void delete(UUID id) {
        if (!repository.deleteById(id)) {
            throw ApiException.notFound("Task not found: " + id);
        }
    }

    /** DONE and CANCELLED are terminal: reopening needs a new task, by design. */
    private void checkTransition(TaskStatus from, TaskStatus to) {
        if (from == to) return;
        if (from == TaskStatus.DONE || from == TaskStatus.CANCELLED) {
            throw ApiException.validation(
                    "Cannot change status of a " + from + " task");
        }
    }

    private String requireTitle(Object value) {
        if (!(value instanceof String) || ((String) value).isBlank()) {
            throw ApiException.validation("title is required");
        }
        String title = ((String) value).trim();
        if (title.length() > MAX_TITLE_LENGTH) {
            throw ApiException.validation("title must be at most " + MAX_TITLE_LENGTH + " characters");
        }
        return title;
    }

    private String optionalString(Object value, String field) {
        if (value == null) return null;
        if (!(value instanceof String)) {
            throw ApiException.validation(field + " must be a string");
        }
        return (String) value;
    }

    private Priority parsePriority(Object value, Priority fallback) {
        if (value == null) return fallback;
        try {
            return Priority.fromString(String.valueOf(value));
        } catch (IllegalArgumentException e) {
            throw ApiException.validation("Unknown priority: " + value);
        }
    }

    private TaskStatus parseStatus(Object value) {
        if (value == null) throw ApiException.validation("status is required");
        try {
            return TaskStatus.fromString(String.valueOf(value));
        } catch (IllegalArgumentException e) {
            throw ApiException.validation("Unknown status: " + value);
        }
    }

    private LocalDate parseDueDate(Object value) {
        if (value == null) return null;
        try {
            return LocalDate.parse(String.valueOf(value));
        } catch (DateTimeParseException e) {
            throw ApiException.validation("dueDate must be YYYY-MM-DD");
        }
    }

    private int parseInt(String value, int fallback, String field) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw ApiException.validation(field + " must be an integer");
        }
    }
}
