package com.neuroboost.service;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import org.springframework.stereotype.Service;

@Service
public class ImagePreprocessor {
    public float[] toNchwFloat(BufferedImage image) {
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

    public BufferedImage fromNchwFloat(float[][][] output) {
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

    public BufferedImage resizeToLimit(BufferedImage input, int maxSize) {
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