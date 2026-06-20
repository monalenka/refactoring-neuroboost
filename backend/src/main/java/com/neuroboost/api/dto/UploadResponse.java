package com.neuroboost.api.dto;

import java.util.UUID;

public record UploadResponse(UUID taskId, String statusUrl) {
}
