package com.neuroboost.api;

import com.neuroboost.api.dto.TaskResponse;
import com.neuroboost.api.dto.UploadResponse;
import com.neuroboost.model.ProcessingTask;
import com.neuroboost.model.TaskStatus;
import com.neuroboost.repository.TaskRepository;
import com.neuroboost.service.TaskOrchestrator;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class TaskController {
    private final TaskOrchestrator taskOrchestrator;
    private final TaskRepository taskRepository;

    public TaskController(TaskOrchestrator taskOrchestrator, TaskRepository taskRepository) {
        this.taskOrchestrator = taskOrchestrator;
        this.taskRepository = taskRepository;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadResponse upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "model_id", defaultValue = "cats-finetuned") String modelId
    ) {
        ProcessingTask task = taskOrchestrator.createTask(file, modelId);
        return new UploadResponse(task.getId(), "/status/" + task.getId());
    }

    @GetMapping("/status/{taskId}")
    public TaskResponse status(@PathVariable UUID taskId) {
        ProcessingTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found: " + taskId));
        return TaskResponse.from(task);
    }

    @GetMapping("/history")
    public List<TaskResponse> history(@RequestParam(name = "limit", defaultValue = "20") int limit) {
        return taskRepository.findRecent(Math.max(1, Math.min(limit, 100))).stream()
                .map(TaskResponse::from)
                .toList();
    }

    @DeleteMapping("/history")
    public void clearHistory() {
        taskRepository.clear();
    }

    @GetMapping("/download/{taskId}")
    public ResponseEntity<FileSystemResource> download(@PathVariable UUID taskId) throws IOException {
        ProcessingTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found: " + taskId));
        if (task.getStatus() != TaskStatus.DONE || task.getOutputPath() == null || !Files.exists(task.getOutputPath())) {
            throw new IllegalStateException("Result is not ready");
        }

        FileSystemResource resource = new FileSystemResource(task.getOutputPath());
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + taskId + ".png\"")
                .body(resource);
    }
}
