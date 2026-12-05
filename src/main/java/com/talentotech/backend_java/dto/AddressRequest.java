package com.talentotech.backend_java.dto;

import com.talentotech.backend_java.model.Address;

import jakarta.validation.constraints.Size;

public record AddressRequest(
        @Size(max = 255, message = "recipientName is too long") String recipientName,
        @Size(max = 255, message = "street is too long") String street,
        @Size(max = 255, message = "city is too long") String city,
        @Size(max = 255, message = "state is too long") String state,
        @Size(max = 20, message = "postalCode is too long") String postalCode,
        @Size(max = 100, message = "country is too long") String country,
        @Size(max = 50, message = "phone is too long") String phone) {

    public Address toAddress() {
        return new Address(recipientName, street, city, state, postalCode, country, phone);
    }
}
