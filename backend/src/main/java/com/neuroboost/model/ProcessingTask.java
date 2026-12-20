package com.neuroboost.model;

import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

public class ProcessingTask {
    private final UUID id;
    private final Instant createdAt;
    private final String modelId;
    private final Path inputPath;
    private Path outputPath;
    private TaskStatus status;
    private String error;
    private long durationMs;
    private UUID userId;

    public ProcessingTask(UUID id, Instant createdAt, UUID userId, String modelId, Path inputPath) {
    this.id = id;
    this.createdAt = createdAt;
    this.userId = userId;
    this.modelId = modelId;
    this.inputPath = inputPath;
    this.status = TaskStatus.QUEUED;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getModelId() {
        return modelId;
    }

    public Path getInputPath() {
        return inputPath;
    }

    public Path getOutputPath() {
        return outputPath;
    }

    public void setOutputPath(Path outputPath) {
        this.outputPath = outputPath;
    }

    public Path getReadyOutputPath() {
        if (status != TaskStatus.DONE || outputPath == null) {
            throw new IllegalStateException("Result is not ready");
        }
        return outputPath;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public String getErrorIfFailed() {
        if (status != TaskStatus.FAILED) {
            throw new IllegalStateException("Task is not failed");
        }
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }
}
