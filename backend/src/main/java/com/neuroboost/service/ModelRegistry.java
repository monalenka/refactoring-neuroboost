package com.neuroboost.service;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import com.neuroboost.config.NeuroboostProperties;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class ModelRegistry implements AutoCloseable {
    private final NeuroboostProperties properties;
    private final OrtEnvironment environment;
    private final ConcurrentHashMap<String, OrtSession> sessions = new ConcurrentHashMap<>();

    public ModelRegistry(NeuroboostProperties properties) {
        this.properties = properties;
        this.environment = OrtEnvironment.getEnvironment();
    }

    public List<ModelInfo> listModels() {
        return properties.getModels().entrySet().stream()
                .map(entry -> {
                    Path path = entry.getValue().getPath();
                    return new ModelInfo(
                            entry.getKey(),
                            entry.getValue().getName(),
                            entry.getValue().getDescription(),
                            path.toString(),
                            Files.exists(path)
                    );
                })
                .toList();
    }

    public boolean hasModel(String modelId) {
        return properties.getModels().containsKey(modelId);
    }

    public OrtSession getSession(String modelId) {
        if (!properties.getModels().containsKey(modelId)) {
            throw new IllegalArgumentException("Unknown model_id: " + modelId);
        }
        return sessions.computeIfAbsent(modelId, this::createSession);
    }

    public OrtEnvironment getEnvironment() {
        return environment;
    }

    private OrtSession createSession(String modelId) {
        Path modelPath = properties.getModels().get(modelId).getPath();
        if (!Files.exists(modelPath)) {
            throw new IllegalStateException("ONNX model not found: " + modelPath);
        }

        try {
            OrtSession.SessionOptions options = new OrtSession.SessionOptions();
            return environment.createSession(modelPath.toString(), options);
        } catch (OrtException ex) {
            throw new IllegalStateException("Cannot load ONNX model: " + modelPath, ex);
        }
    }

    @Override
    public void close() throws OrtException {
        for (Map.Entry<String, OrtSession> entry : sessions.entrySet()) {
            entry.getValue().close();
        }
        sessions.clear();
        environment.close();
    }

    public record ModelInfo(String id, String name, String description, String path, boolean available) {
    }
}
