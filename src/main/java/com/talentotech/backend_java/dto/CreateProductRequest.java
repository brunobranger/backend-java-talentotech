package com.talentotech.backend_java.dto;

import java.math.BigDecimal;

import com.talentotech.backend_java.model.Audience;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record CreateProductRequest(
        @NotBlank(message = "Name cannot be null nor empty or just spaces") String name,
        @NotNull(message = "Description cannot be null, but it can be empty") String description,
        @NotNull(message = "Price cannot be null") @Positive(message = "Price must be positive") BigDecimal price,
        @PositiveOrZero(message = "Stock cannot be negative") int stock,
        Long categoryId,
        Audience audience) {

    public CreateProductRequest(String name, String description, BigDecimal price, int stock, Long categoryId) {
        this(name, description, price, stock, categoryId, null);
    }
}
