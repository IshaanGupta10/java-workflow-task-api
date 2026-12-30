package com.ishaangupta.taskapi;

public enum TaskStatus {
    OPEN, IN_PROGRESS, DONE, CANCELLED;

    public static TaskStatus fromString(String value) {
        if (value == null) return null;
        return TaskStatus.valueOf(value.trim().toUpperCase());
    }
}
