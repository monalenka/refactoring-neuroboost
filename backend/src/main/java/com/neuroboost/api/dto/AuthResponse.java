package com.neuroboost.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuthResponse(String token, String message, String error) {
    public static AuthResponse token(String token) {
        return new AuthResponse(token, null, null);
    }

    public static AuthResponse message(String message) {
        return new AuthResponse(null, message, null);
    }

    public static AuthResponse error(String error) {
        return new AuthResponse(null, null, error);
    }
}