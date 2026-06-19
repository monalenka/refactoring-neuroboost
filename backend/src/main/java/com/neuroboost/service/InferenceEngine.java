package com.neuroboost.service;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.FloatBuffer;
import java.nio.file.Path;
import java.util.Collections;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Service;

@Service
public class InferenceEngine {
    private final ModelRegistry modelRegistry;

    public InferenceEngine(ModelRegistry modelRegistry) {
        this.modelRegistry = modelRegistry;
    }

    public Path enhance(Path inputPath, Path outputPath, String modelId) {
        try {
            BufferedImage input = ImageIO.read(inputPath.toFile());
            if (input == null) {
                throw new IllegalArgumentException("Invalid image file: " + inputPath);
            }

            BufferedImage image = enhance(input, modelId);
            ImageIO.write(image, "png", outputPath.toFile());
            return outputPath;
        } catch (IOException ex) {
            throw new IllegalStateException("Inference failed", ex);
        }
    }

    public BufferedImage enhance(BufferedImage input, String modelId) {
        OrtSession session = modelRegistry.getSession(modelId);
        String inputName = session.getInputNames().iterator().next();
        float[] inputData = toNchwFloat(input);
        long[] shape = new long[]{1, 3, input.getHeight(), input.getWidth()};

        try (OnnxTensor tensor = OnnxTensor.createTensor(
                modelRegistry.getEnvironment(),
                FloatBuffer.wrap(inputData),
                shape
        );
             OrtSession.Result result = session.run(Collections.singletonMap(inputName, tensor))) {
            Object value = result.get(0).getValue();
            if (!(value instanceof float[][][][] output)) {
                throw new IllegalStateException("Unexpected ONNX output type: " + value.getClass());
            }
            return fromNchwFloat(output[0]);
        } catch (OrtException ex) {
            throw new IllegalStateException("Inference failed", ex);
        }
    }

    private float[] toNchwFloat(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        float[] data = new float[3 * width * height];
        int plane = width * height;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);
                int offset = y * width + x;
                data[offset] = ((rgb >> 16) & 0xFF) / 255.0f;
                data[plane + offset] = ((rgb >> 8) & 0xFF) / 255.0f;
                data[2 * plane + offset] = (rgb & 0xFF) / 255.0f;
            }
        }
        return data;
    }

    private BufferedImage fromNchwFloat(float[][][] output) {
        int height = output[0].length;
        int width = output[0][0].length;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int r = toByte(output[0][y][x]);
                int g = toByte(output[1][y][x]);
                int b = toByte(output[2][y][x]);
                image.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }
        return image;
    }

    private int toByte(float value) {
        int scaled = Math.round(Math.max(0.0f, Math.min(1.0f, value)) * 255.0f);
        return Math.max(0, Math.min(255, scaled));
    }
}
