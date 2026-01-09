package com.contentagg.common.config;

/**
 * Exception thrown when the Config Client encounters an error.
 * <p>
 * This exception wraps various failure scenarios including:
 * - HTTP communication failures
 * - JSON parsing errors
 * - Circuit breaker trips
 * - Timeout errors
 * - Configuration validation failures
 */
public class ConfigClientException extends RuntimeException {

    /**
     * Constructs a new exception with the specified detail message.
     *
     * @param message the detail message
     */
    public ConfigClientException(String message) {
        super(message);
    }

    /**
     * Constructs a new exception with the specified detail message and cause.
     *
     * @param message the detail message
     * @param cause   the cause of this exception
     */
    public ConfigClientException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Constructs a new exception with the specified cause.
     *
     * @param cause the cause of this exception
     */
    public ConfigClientException(Throwable cause) {
        super(cause);
    }
}
