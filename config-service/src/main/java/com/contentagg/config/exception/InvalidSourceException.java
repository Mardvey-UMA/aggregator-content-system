package com.contentagg.config.exception;

/**
 * Exception thrown when source configuration is invalid.
 */
public class InvalidSourceException extends RuntimeException {

    public InvalidSourceException(String message) {
        super(message);
    }

    public InvalidSourceException(String message, Throwable cause) {
        super(message, cause);
    }
}
