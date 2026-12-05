package com.talentotech.backend_java.exception;

public class ShipmentNotFoundException extends ResourceNotFoundException {
    public ShipmentNotFoundException(String publicId) {
        super("The shipment with public id " + publicId + " not found");
    }
}
