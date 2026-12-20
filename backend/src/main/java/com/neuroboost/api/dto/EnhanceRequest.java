package com.neuroboost.api.dto;

import org.springframework.web.bind.annotation.BindParam;
import org.springframework.web.multipart.MultipartFile;

public record EnhanceRequest(
        @BindParam("file") MultipartFile file,
        @BindParam("model_id") String modelId
) {
    public EnhanceRequest {
        if (modelId == null) {
            modelId = "cats-finetuned";
        }
    }
}