package com.talentotech.backend_java.dto;

import com.talentotech.backend_java.model.Address;

public record AddressResponse(
        String recipientName,
        String street,
        String city,
        String state,
        String postalCode,
        String country,
        String phone) {

    public static AddressResponse from(Address address) {
        if (address == null) {
            return null;
        }
        return new AddressResponse(
                address.getRecipientName(),
                address.getStreet(),
                address.getCity(),
                address.getState(),
                address.getPostalCode(),
                address.getCountry(),
                address.getPhone());
    }
}
