package com.talentotech.backend_java.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.talentotech.backend_java.model.Payment;

public record PaymentResponse(
        String publicId,
        String orderPublicId,
        String provider,
        String status,
        BigDecimal amount,
        String currency,
        String transactionId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getPublicId(),
                payment.getOrder().getPublicId(),
                payment.getProvider(),
                payment.getStatus().name(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getTransactionId(),
                payment.getCreatedAt(),
                payment.getUpdatedAt());
    }
}
