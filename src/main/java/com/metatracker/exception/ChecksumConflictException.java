package com.metatracker.exception;

public class ChecksumConflictException extends RuntimeException {

    /**
     * Creates a checksum conflict exception.
     *
     * @param message exception message
     */
    public ChecksumConflictException(String message) {
        super(message);
    }
}
