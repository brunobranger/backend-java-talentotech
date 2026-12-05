package com.talentotech.backend_java.exception;

public class CartNotFoundException extends ResourceNotFoundException {
    public CartNotFoundException(String token) {
        super("The cart with token " + token + " not found");
    }
}
