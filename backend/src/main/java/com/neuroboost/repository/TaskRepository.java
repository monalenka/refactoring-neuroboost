package com.neuroboost.repository;

import com.neuroboost.model.ProcessingTask;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class TaskRepository {
    private final ConcurrentHashMap<UUID, ProcessingTask> tasks = new ConcurrentHashMap<>();

    public ProcessingTask save(ProcessingTask task) {
        tasks.put(task.getId(), task);
        return task;
    }

    public Optional<ProcessingTask> findById(UUID id) {
        return Optional.ofNullable(tasks.get(id));
    }

    public List<ProcessingTask> findRecent(int limit) {
        return tasks.values().stream()
                .sorted(Comparator.comparing(ProcessingTask::getCreatedAt).reversed())
                .limit(limit)
                .toList();
    }

    public void clear() {
        tasks.clear();
    }

    public List<ProcessingTask> findByUserIdOrderByCreatedAtDesc(UUID userId, int limit) {
        return tasks.values().stream()
                .filter(t -> t.getUserId().equals(userId))
                .sorted(Comparator.comparing(ProcessingTask::getCreatedAt).reversed())
                .limit(limit)
                .toList();
    }
}
