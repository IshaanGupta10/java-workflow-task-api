package com.ishaangupta.taskapi;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Default repository: zero setup, used for local runs and tests. */
public class InMemoryTaskRepository implements TaskRepository {
    private final Map<UUID, Task> store = new ConcurrentHashMap<>();

    @Override public Task save(Task task) {
        store.put(task.getId(), task);
        return task;
    }

    @Override public Optional<Task> findById(UUID id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override public List<Task> findAll(TaskStatus status, int limit, int offset) {
        List<Task> all = new ArrayList<>(store.values());
        all.sort(Comparator.comparing(Task::getCreatedAt).reversed());
        List<Task> page = new ArrayList<>();
        int skipped = 0;
        for (Task task : all) {
            if (status != null && task.getStatus() != status) continue;
            if (skipped++ < offset) continue;
            if (page.size() >= limit) break;
            page.add(task);
        }
        return page;
    }

    @Override public boolean deleteById(UUID id) {
        return store.remove(id) != null;
    }
}
