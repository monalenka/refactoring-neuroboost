package com.neuroboost.config;

import java.util.List;

public final class SecurityConstants {
    public static final String ALLOWED_ORIGIN = "http://localhost:4200";
    public static final List<String> PUBLIC_PATHS = List.of("/auth/**", "/health", "/models", "/h2-console/**");

    private SecurityConstants() {
    }
}