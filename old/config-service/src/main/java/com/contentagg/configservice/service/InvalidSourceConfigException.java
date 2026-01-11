package com.contentagg.configservice.service;

public class InvalidSourceConfigException extends RuntimeException {
    public InvalidSourceConfigException(String message) {
        super(message);
    }
}
