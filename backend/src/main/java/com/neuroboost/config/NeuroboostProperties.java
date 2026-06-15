package com.neuroboost.config;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "neuroboost")
public class NeuroboostProperties {
    private Path storageDir = Path.of("storage");
    private int maxImageSizePx = 2048;
    private Map<String, ModelProperties> models = new HashMap<>();

    public Path getStorageDir() {
        return storageDir;
    }

    public void setStorageDir(Path storageDir) {
        this.storageDir = storageDir;
    }

    public int getMaxImageSizePx() {
        return maxImageSizePx;
    }

    public void setMaxImageSizePx(int maxImageSizePx) {
        this.maxImageSizePx = maxImageSizePx;
    }

    public Map<String, ModelProperties> getModels() {
        return models;
    }

    public void setModels(Map<String, ModelProperties> models) {
        this.models = models;
    }

    public static class ModelProperties {
        private String name;
        private Path path;
        private String description;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Path getPath() {
            return path;
        }

        public void setPath(Path path) {
            this.path = path;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }
    }
}
