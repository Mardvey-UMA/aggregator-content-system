package com.contentagg.parser.configuration;

import com.google.protobuf.GeneratedMessageV3;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Parser;
import org.apache.kafka.common.errors.SerializationException;
import org.apache.kafka.common.serialization.Deserializer;

import java.util.Map;

/**
 * Custom Protobuf Deserializer that doesn't require Schema Registry
 * Uses the generated Protobuf classes' parser
 */
public class ProtobufDeserializer<T extends GeneratedMessageV3> implements Deserializer<T> {

    private final Parser<T> parser;

    /**
     * Constructor for use with Kafka. Parser will be set via configuration.
     */
    @SuppressWarnings("unchecked")
    public ProtobufDeserializer() {
        this.parser = null;
    }

    /**
     * Constructor with explicit parser
     */
    public ProtobufDeserializer(Parser<T> parser) {
        this.parser = parser;
    }

    @Override
    public void configure(Map<String, ?> configs, boolean isKey) {
        // Parser can be configured if needed in the future
    }

    @Override
    public T deserialize(String topic, byte[] data) {
        if (data == null) {
            return null;
        }

        try {
            if (parser == null) {
                throw new IllegalStateException(
                    "Parser not configured. Use setParser() or configure via properties."
                );
            }
            return parser.parseFrom(data);
        } catch (InvalidProtocolBufferException e) {
            throw new SerializationException("Error deserializing Protobuf message", e);
        }
    }

    @Override
    public void close() {
        // No resources to close
    }
}
