package com.talentotech.backend_java.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateShipmentRequest(
        @NotBlank(message = "carrier is required")
        @Size(max = 100, message = "carrier is too long")
        String carrier,

        @Size(max = 255, message = "trackingNumber is too long")
        String trackingNumber,

        @Valid
        AddressRequest address) {
}
