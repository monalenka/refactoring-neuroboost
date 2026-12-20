package com.neuroboost.api;

import com.neuroboost.config.NeuroboostProperties;
import com.neuroboost.service.ImagePreprocessor;
import com.neuroboost.service.ImageValidator;
import com.neuroboost.service.InferenceEngine;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class EnhanceController {
    private final InferenceEngine inferenceEngine;
    private final ImageValidator imageValidator;
    private final ImagePreprocessor imagePreprocessor;
    private final int maxImageSizePx;

    public EnhanceController(
            InferenceEngine inferenceEngine,
            ImageValidator imageValidator,
            ImagePreprocessor imagePreprocessor,
            NeuroboostProperties properties
    ) {
        this.inferenceEngine = inferenceEngine;
        this.imageValidator = imageValidator;
        this.imagePreprocessor = imagePreprocessor;
        this.maxImageSizePx = properties.getMaxImageSizePx();
    }

    @PostMapping(value = "/enhance", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> enhance(
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "model_id", defaultValue = "cats-finetuned") String modelId,
            @RequestParam(name = "outscale", defaultValue = "4") double outscale,
            @RequestParam(name = "max_size", defaultValue = "800") int maxSize
    ) throws IOException {
        if (Double.compare(outscale, 4.0d) != 0) {
            throw new IllegalArgumentException("ONNX Real-ESRGAN export supports only fixed outscale=4.");
        }
        imageValidator.validate(file);

        BufferedImage input = readImage(file);
        BufferedImage resized = imagePreprocessor.resizeToLimit(input, Math.min(maxSize, maxImageSizePx));
        BufferedImage output = inferenceEngine.enhance(resized, modelId);

        return buildResponse(serializePng(output), modelId);
    }

    private BufferedImage readImage(MultipartFile file) throws IOException {
        BufferedImage input = ImageIO.read(file.getInputStream());
        if (input == null) {
            throw new IllegalArgumentException("Invalid image file");
        }
        return input;
    }

    private byte[] serializePng(BufferedImage output) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        ImageIO.write(output, "png", buffer);
        return buffer.toByteArray();
    }

    private ResponseEntity<byte[]> buildResponse(byte[] bytes, String modelId) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"enhanced.png\"")
                .header("X-Model-Id", modelId)
                .body(bytes);
    }
}
