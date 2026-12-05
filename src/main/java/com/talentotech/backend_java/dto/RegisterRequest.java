package com.talentotech.backend_java.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "email is required")
        @Email(message = "email must be valid")
        @Size(max = 255, message = "email is too long")
        String email,

        @NotBlank(message = "password is required")
        @Size(min = 8, max = 100, message = "password must have between 8 and 100 characters")
        String password) {
}
