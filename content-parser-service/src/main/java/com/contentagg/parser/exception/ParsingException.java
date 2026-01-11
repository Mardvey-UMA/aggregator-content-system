package com.contentagg.parser.exception;

public class ParsingException extends RuntimeException {

    private final String source;
    private final String externalId;
    private final String errorCode;

    public ParsingException(String message, String source, String externalId) {
        super(message);
        this.source = source;
        this.externalId = externalId;
        this.errorCode = "PARSING_ERROR";
    }

    public ParsingException(String message, String source, String externalId, Throwable cause) {
        super(message, cause);
        this.source = source;
        this.externalId = externalId;
        this.errorCode = "PARSING_ERROR";
    }

    public ParsingException(String message, String source, String externalId,
                           String errorCode, Throwable cause) {
        super(message, cause);
        this.source = source;
        this.externalId = externalId;
        this.errorCode = errorCode;
    }

    public String getSource() {
        return source;
    }

    public String getExternalId() {
        return externalId;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
