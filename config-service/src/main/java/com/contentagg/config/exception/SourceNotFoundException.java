package com.contentagg.config.exception;

/**
 * Exception thrown when a source is not found.
 */
public class SourceNotFoundException extends RuntimeException {

    public SourceNotFoundException(String message) {
        super(message);
    }
}
