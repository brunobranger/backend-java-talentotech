package com.talentotech.backend_java.exception;

public class OrderNotFoundException extends ResourceNotFoundException {
    public OrderNotFoundException(String publicId) {
        super("The order with id " + publicId + " not found");
    }
}
