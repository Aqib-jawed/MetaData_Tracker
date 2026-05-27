package com.metatracker.exception;

public class ResourceNotFoundException extends RuntimeException {

    /**
     * Creates a not found exception.
     *
     * @param message exception message
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
