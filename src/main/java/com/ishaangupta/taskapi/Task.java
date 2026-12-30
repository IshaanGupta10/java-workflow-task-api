package com.ishaangupta.taskapi;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public class Task {
    private final UUID id;
    private String title;
    private String description;
    private TaskStatus status;
    private Priority priority;
    private LocalDate dueDate;
    private final Instant createdAt;
    private Instant updatedAt;

    public Task(UUID id, String title, String description, TaskStatus status,
                Priority priority, LocalDate dueDate, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.dueDate = dueDate;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public TaskStatus getStatus() { return status; }
    public Priority getPriority() { return priority; }
    public LocalDate getDueDate() { return dueDate; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setTitle(String title) { this.title = title; touch(); }
    public void setDescription(String description) { this.description = description; touch(); }
    public void setStatus(TaskStatus status) { this.status = status; touch(); }
    public void setPriority(Priority priority) { this.priority = priority; touch(); }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; touch(); }

    private void touch() { this.updatedAt = Instant.now(); }
}
