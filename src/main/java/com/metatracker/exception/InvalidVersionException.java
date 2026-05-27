package com.metatracker.exception;

public class InvalidVersionException extends RuntimeException {

    /**
     * Creates an invalid version exception.
     *
     * @param message exception message
     */
    public InvalidVersionException(String message) {
        super(message);
    }
}
