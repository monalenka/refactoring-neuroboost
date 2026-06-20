package com.neuroboost.api;

import com.neuroboost.config.NeuroboostProperties;
import com.neuroboost.service.InferenceEngine;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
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
    private final int maxImageSizePx;

    public EnhanceController(
            InferenceEngine inferenceEngine,
            NeuroboostProperties properties
    ) {
        this.inferenceEngine = inferenceEngine;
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
        validateEnhanceUpload(file);

        BufferedImage input = ImageIO.read(file.getInputStream());
        if (input == null) {
            throw new IllegalArgumentException("Invalid image file");
        }

        BufferedImage resized = resizeToLimit(input, Math.min(maxSize, maxImageSizePx));
        BufferedImage output = inferenceEngine.enhance(resized, modelId);

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        ImageIO.write(output, "png", buffer);

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"enhanced.png\"")
                .header("X-Model-Id", modelId)
                .body(buffer.toByteArray());
    }

    private void validateEnhanceUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file is required");
        }

        String contentType = file.getContentType();
        if (!"image/jpeg".equals(contentType) && !"image/png".equals(contentType)) {
            throw new IllegalArgumentException("Unsupported image format. Use JPEG or PNG.");
        }
    }

    private BufferedImage resizeToLimit(BufferedImage input, int maxSize) {
        if (input.getWidth() <= maxSize && input.getHeight() <= maxSize) {
            return toRgb(input);
        }

        double scale = Math.min((double) maxSize / input.getWidth(), (double) maxSize / input.getHeight());
        int width = Math.max(1, (int) Math.round(input.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(input.getHeight() * scale));

        BufferedImage resized = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = resized.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(input, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return resized;
    }

    private BufferedImage toRgb(BufferedImage input) {
        if (input.getType() == BufferedImage.TYPE_INT_RGB) {
            return input;
        }

        BufferedImage rgb = new BufferedImage(input.getWidth(), input.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = rgb.createGraphics();
        try {
            graphics.drawImage(input, 0, 0, null);
        } finally {
            graphics.dispose();
        }
        return rgb;
    }
}
