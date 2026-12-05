package com.talentotech.backend_java.dto;

import java.time.LocalDateTime;

import com.talentotech.backend_java.model.User;

public record UserResponse(
        Long id,
        String email,
        String role,
        LocalDateTime createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getRole().name(),
                user.getCreatedAt());
    }
}
