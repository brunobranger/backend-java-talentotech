package com.talentotech.backend_java.exception;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String productName, int requested) {
        super("Insufficient stock for product '" + productName + "' (requested " + requested + ")");
    }
}
