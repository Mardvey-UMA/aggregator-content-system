package com.contentagg.config.api;

import com.contentagg.config.exception.InvalidSourceException;
import com.contentagg.config.exception.SourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

/**
 * Global exception handler for REST API.
 * Provides consistent error responses across all endpoints.
 *
 * Uses RFC 7807 Problem Details for HTTP APIs.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handle SourceNotFoundException
     */
    @ExceptionHandler(SourceNotFoundException.class)
    public ProblemDetail handleSourceNotFoundException(
            SourceNotFoundException ex,
            WebRequest request) {

        log.warn("Source not found: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                ex.getMessage()
        );

        problemDetail.setType(URI.create("https://api.contentagg.com/errors/not-found"));
        problemDetail.setProperty("timestamp", Instant.now().toString());
        problemDetail.setProperty("error_code", "SOURCE_NOT_FOUND");
        problemDetail.setInstance(URI.create(request.getDescription(false).replace("uri=", "")));

        return problemDetail;
    }

    /**
     * Handle InvalidSourceException
     */
    @ExceptionHandler(InvalidSourceException.class)
    public ProblemDetail handleInvalidSourceException(
            InvalidSourceException ex,
            WebRequest request) {

        log.warn("Invalid source configuration: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                ex.getMessage()
        );

        problemDetail.setType(URI.create("https://api.contentagg.com/errors/invalid-source"));
        problemDetail.setProperty("timestamp", Instant.now().toString());
        problemDetail.setProperty("error_code", "INVALID_SOURCE");
        problemDetail.setInstance(URI.create(request.getDescription(false).replace("uri=", "")));

        return problemDetail;
    }

    /**
     * Handle generic exceptions
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGenericException(
            Exception ex,
            WebRequest request) {

        log.error("Unexpected error", ex);

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred"
        );

        problemDetail.setType(URI.create("https://api.contentagg.com/errors/internal-error"));
        problemDetail.setProperty("timestamp", Instant.now().toString());
        problemDetail.setProperty("error_code", "INTERNAL_ERROR");
        problemDetail.setInstance(URI.create(request.getDescription(false).replace("uri=", "")));
        problemDetail.setProperty("trace_id", UUID.randomUUID().toString());

        return problemDetail;
    }
}
