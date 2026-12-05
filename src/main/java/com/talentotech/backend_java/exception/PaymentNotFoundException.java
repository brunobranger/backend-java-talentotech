package com.talentotech.backend_java.exception;

public class PaymentNotFoundException extends ResourceNotFoundException {
    public PaymentNotFoundException(String publicId) {
        super("The payment with public id " + publicId + " not found");
    }
}
