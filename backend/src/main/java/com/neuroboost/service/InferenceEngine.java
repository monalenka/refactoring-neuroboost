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
    private final ImagePreprocessor imagePreprocessor;

    public InferenceEngine(ModelRegistry modelRegistry, ImagePreprocessor imagePreprocessor) {
        this.modelRegistry = modelRegistry;
        this.imagePreprocessor = imagePreprocessor;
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
        float[] inputData = imagePreprocessor.toNchwFloat(input);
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
            return imagePreprocessor.fromNchwFloat(output[0]);
        } catch (OrtException ex) {
            throw new IllegalStateException("Inference failed", ex);
        }
    }
}
