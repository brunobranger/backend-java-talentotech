package com.talentotech.backend_java.exception;

public class EmptyCartException extends RuntimeException {
    public EmptyCartException() {
        super("Cannot checkout an empty cart");
    }
}
