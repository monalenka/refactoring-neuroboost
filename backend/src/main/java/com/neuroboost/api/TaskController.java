package com.neuroboost.api;

import com.neuroboost.api.dto.TaskResponse;
import com.neuroboost.api.dto.UploadResponse;
import com.neuroboost.config.SecurityConstants;
import com.neuroboost.model.ProcessingTask;
import com.neuroboost.model.TaskStatus;
import com.neuroboost.model.User;
import com.neuroboost.repository.TaskRepository;
import com.neuroboost.service.CurrentUserService;
import com.neuroboost.service.TaskOrchestrator;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;

@RestController
@CrossOrigin(origins = SecurityConstants.ALLOWED_ORIGIN, allowCredentials = "true", allowedHeaders = "*")
public class TaskController {

    private final TaskOrchestrator taskOrchestrator;
    private final TaskRepository taskRepository;
    private final CurrentUserService currentUserService;

    public TaskController(TaskOrchestrator taskOrchestrator,
                          TaskRepository taskRepository,
                          CurrentUserService currentUserService) {
        this.taskOrchestrator = taskOrchestrator;
        this.taskRepository = taskRepository;
        this.currentUserService = currentUserService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadResponse upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "model_id", defaultValue = "cats-finetuned") String modelId
    ) {
        User user = currentUserService.currentUser();
        ProcessingTask task = taskOrchestrator.createTask(file, modelId, user.getId());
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
        User user = currentUserService.currentUser();
        return taskRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), Math.min(limit, 100))
                .stream()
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