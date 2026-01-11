package com.contentagg.parser.exception;

public class KafkaPublishException extends RuntimeException {

    private final String topic;
    private final String eventType;

    public KafkaPublishException(String message, String topic, String eventType) {
        super(message);
        this.topic = topic;
        this.eventType = eventType;
    }

    public KafkaPublishException(String message, String topic, String eventType, Throwable cause) {
        super(message, cause);
        this.topic = topic;
        this.eventType = eventType;
    }

    public String getTopic() {
        return topic;
    }

    public String getEventType() {
        return eventType;
    }
}
