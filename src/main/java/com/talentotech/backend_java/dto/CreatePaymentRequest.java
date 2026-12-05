package com.talentotech.backend_java.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreatePaymentRequest(
        @NotBlank(message = "provider is required")
        @Size(max = 50, message = "provider is too long")
        String provider,

        @Positive(message = "amount must be positive")
        BigDecimal amount) {
}
