package com.neuroboost.service;

import com.neuroboost.config.NeuroboostProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {
    private final Path storageDir;

    public FileStorageService(NeuroboostProperties properties) throws IOException {
        this.storageDir = properties.getStorageDir().toAbsolutePath().normalize();
        Files.createDirectories(inputDir());
        Files.createDirectories(outputDir());
    }

    public Path saveInput(UUID taskId, MultipartFile file) throws IOException {
        String extension = extensionOf(file.getOriginalFilename());
        Path target = inputDir().resolve(taskId + extension);
        try (InputStream input = file.getInputStream()) {
            Files.copy(input, target);
        }
        return target;
    }

    public Path outputPath(UUID taskId) {
        return outputDir().resolve(taskId + ".png");
    }

    private Path inputDir() {
        return storageDir.resolve("input");
    }

    private Path outputDir() {
        return storageDir.resolve("output");
    }

    private String extensionOf(String filename) {
        if (filename == null) {
            return ".img";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return ".img";
        }
        return filename.substring(dot).toLowerCase();
    }
}
