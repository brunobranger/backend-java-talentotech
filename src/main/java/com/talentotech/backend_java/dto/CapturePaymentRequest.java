package com.talentotech.backend_java.dto;

import jakarta.validation.constraints.Size;

public record CapturePaymentRequest(
        @Size(max = 255, message = "transactionId is too long")
        String transactionId) {
}
