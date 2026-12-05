package com.talentotech.backend_java.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddCartItemRequest(
        @NotNull(message = "productId is required") Long productId,
        @Positive(message = "quantity must be positive") int quantity) {
}
