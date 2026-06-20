package com.neuroboost.api;

import com.neuroboost.service.ModelRegistry;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ModelController {
    private final ModelRegistry modelRegistry;

    public ModelController(ModelRegistry modelRegistry) {
        this.modelRegistry = modelRegistry;
    }

    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse("ok", modelRegistry.listModels());
    }

    @GetMapping("/models")
    public List<ModelRegistry.ModelInfo> models() {
        return modelRegistry.listModels();
    }

    public record HealthResponse(String status, List<ModelRegistry.ModelInfo> models) {
    }
}
