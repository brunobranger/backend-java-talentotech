package com.talentotech.backend_java.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CheckoutRequest(
        @NotBlank(message = "email is required")
        @Email(message = "email must be valid")
        @Size(max = 255, message = "email is too long")
        String email,

        @Size(max = 1000, message = "notes are too long")
        String notes,

        @Valid
        AddressRequest shippingAddress) {

    public CheckoutRequest(String email, String notes) {
        this(email, notes, null);
    }
}
