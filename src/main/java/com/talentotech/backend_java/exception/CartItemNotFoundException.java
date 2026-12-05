package com.talentotech.backend_java.exception;

public class CartItemNotFoundException extends ResourceNotFoundException {
    public CartItemNotFoundException(Long id) {
        super("The cart item with id " + id + " not found");
    }
}
