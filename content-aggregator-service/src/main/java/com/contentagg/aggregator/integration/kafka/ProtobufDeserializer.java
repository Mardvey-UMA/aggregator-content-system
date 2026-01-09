package com.contentagg.aggregator.integration.kafka;

import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.Parser;
import org.apache.kafka.common.errors.SerializationException;
import org.apache.kafka.common.serialization.Deserializer;

/**
 * Custom Kafka deserializer for Protocol Buffers messages.
 * Used for deserializing raw content messages from Kafka topics.
 */
public class ProtobufDeserializer<T extends Message> implements Deserializer<T> {

    private Parser<T> parser;

    public ProtobufDeserializer() {
    }

    public ProtobufDeserializer(Parser<T> parser) {
        this.parser = parser;
    }

    @Override
    public T deserialize(String topic, byte[] data) {
        if (data == null) {
            return null;
        }

        try {
            if (parser == null) {
                throw new IllegalStateException("Parser must be set");
            }
            return parser.parseFrom(data);
        } catch (InvalidProtocolBufferException e) {
            throw new SerializationException("Failed to deserialize protobuf message", e);
        }
    }

    public void setParser(Parser<T> parser) {
        this.parser = parser;
    }
}
