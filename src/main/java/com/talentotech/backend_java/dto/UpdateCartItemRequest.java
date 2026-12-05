package com.talentotech.backend_java.dto;

import jakarta.validation.constraints.Positive;

public record UpdateCartItemRequest(
        @Positive(message = "quantity must be positive") int quantity) {
}
