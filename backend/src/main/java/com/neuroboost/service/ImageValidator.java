package com.neuroboost.service;

import com.neuroboost.config.NeuroboostProperties;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImageValidator {
    private final int maxImageSizePx;

    public ImageValidator(NeuroboostProperties properties) {
        this.maxImageSizePx = properties.getMaxImageSizePx();
    }

    public void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file is required");
        }

        String contentType = file.getContentType();
        if (!"image/jpeg".equals(contentType) && !"image/png".equals(contentType)) {
            throw new IllegalArgumentException("Unsupported image format. Use JPEG or PNG.");
        }

        try {
            BufferedImage image = ImageIO.read(file.getInputStream());
            if (image == null) {
                throw new IllegalArgumentException("Invalid image file");
            }
            if (image.getWidth() > maxImageSizePx || image.getHeight() > maxImageSizePx) {
                throw new IllegalArgumentException("Image dimensions exceed " + maxImageSizePx + " px");
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("Invalid image file", ex);
        }
    }
}
