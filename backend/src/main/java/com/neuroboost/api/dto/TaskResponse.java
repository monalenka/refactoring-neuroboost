package com.neuroboost.api.dto;

import com.neuroboost.model.ProcessingTask;
import com.neuroboost.model.TaskStatus;
import java.time.Instant;
import java.util.UUID;

public record TaskResponse(
        UUID taskId,
        Instant createdAt,
        String modelId,
        TaskStatus status,
        String downloadUrl,
        String error,
        long durationMs
) {
    public static TaskResponse from(ProcessingTask task) {
        String downloadUrl = task.getOutputPath() == null ? null : "/download/" + task.getId();
        String error = task.getStatus() == TaskStatus.FAILED ? task.getErrorIfFailed() : null;
        return new TaskResponse(
                task.getId(),
                task.getCreatedAt(),
                task.getModelId(),
                task.getStatus(),
                downloadUrl,
                error,
                task.getDurationMs()
        );
    }
}
