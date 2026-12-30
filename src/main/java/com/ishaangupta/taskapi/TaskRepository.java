package com.ishaangupta.taskapi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskRepository {
    Task save(Task task);
    Optional<Task> findById(UUID id);
    /** status may be null for no filter. Results newest first. */
    List<Task> findAll(TaskStatus status, int limit, int offset);
    boolean deleteById(UUID id);
}
