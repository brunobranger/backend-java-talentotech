package com.talentotech.backend_java.dto;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresIn,
        UserResponse user) {
}
