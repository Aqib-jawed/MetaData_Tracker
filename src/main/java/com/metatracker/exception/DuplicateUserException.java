package com.metatracker.exception;

public class DuplicateUserException extends RuntimeException {

    /**
     * Creates a duplicate user exception.
     *
     * @param message exception message
     */
    public DuplicateUserException(String message) {
        super(message);
    }
}
