package com.contentagg.common.kafka;

import com.google.protobuf.Parser;
import org.apache.kafka.common.serialization.Deserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Kafka deserializer for Protobuf messages.
 * Uses Protobuf parser to deserialize byte arrays back to message objects.
 *
 * @param <T> the Protobuf message type
 */
public class ProtobufDeserializer<T> implements Deserializer<T> {

    private static final Logger log = LoggerFactory.getLogger(ProtobufDeserializer.class);

    private final Parser<T> parser;

    /**
     * Constructor with parser.
     *
     * @param parser the Protobuf parser for the message type
     */
    public ProtobufDeserializer(Parser<T> parser) {
        this.parser = parser;
    }

    @Override
    public T deserialize(String topic, byte[] data) {
        if (data == null) {
            return null;
        }

        try {
            return parser.parseFrom(data);
        } catch (Exception e) {
            log.error("Failed to deserialize Protobuf message from topic: {}", topic, e);
            throw new RuntimeException("Failed to deserialize Protobuf message", e);
        }
    }
}
