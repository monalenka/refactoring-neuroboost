package com.neuroboost.service;

import com.neuroboost.model.ProcessingTask;
import com.neuroboost.model.TaskStatus;
import com.neuroboost.repository.TaskRepository;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class TaskOrchestrator {
    private final ImageValidator imageValidator;
    private final FileStorageService fileStorageService;
    private final TaskRepository taskRepository;
    private final InferenceEngine inferenceEngine;
    private final ModelRegistry modelRegistry;

    public TaskOrchestrator(
            ImageValidator imageValidator,
            FileStorageService fileStorageService,
            TaskRepository taskRepository,
            InferenceEngine inferenceEngine,
            ModelRegistry modelRegistry
    ) {
        this.imageValidator = imageValidator;
        this.fileStorageService = fileStorageService;
        this.taskRepository = taskRepository;
        this.inferenceEngine = inferenceEngine;
        this.modelRegistry = modelRegistry;
    }

    public ProcessingTask createTask(MultipartFile file, String modelId) {
        if (!modelRegistry.hasModel(modelId)) {
            throw new IllegalArgumentException("Unknown model_id: " + modelId);
        }
        imageValidator.validate(file);
        UUID taskId = UUID.randomUUID();
        try {
            Path inputPath = fileStorageService.saveInput(taskId, file);
            ProcessingTask task = new ProcessingTask(taskId, Instant.now(), modelId, inputPath);
            taskRepository.save(task);
            CompletableFuture.runAsync(() -> runInference(task.getId()));
            return task;
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot create task", ex);
        }
    }

    public void runInference(UUID taskId) {
        ProcessingTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found: " + taskId));
        task.setStatus(TaskStatus.RUNNING);
        Instant startedAt = Instant.now();
        taskRepository.save(task);

        try {
            Path outputPath = fileStorageService.outputPath(taskId);
            inferenceEngine.enhance(task.getInputPath(), outputPath, task.getModelId());
            task.setOutputPath(outputPath);
            task.setStatus(TaskStatus.DONE);
        } catch (Exception ex) {
            task.setStatus(TaskStatus.FAILED);
            task.setError(ex.getMessage());
        } finally {
            task.setDurationMs(Duration.between(startedAt, Instant.now()).toMillis());
            taskRepository.save(task);
        }
    }
}
