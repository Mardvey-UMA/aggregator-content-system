package com.contentagg.aggregator.integration.kafka;

import com.google.protobuf.Message;
import org.apache.kafka.common.serialization.Serializer;

/**
 * Custom Kafka serializer for Protocol Buffers messages.
 * Used for serializing unified content messages before sending to Kafka topics.
 */
public class ProtobufSerializer<T extends Message> implements Serializer<T> {

    @Override
    public byte[] serialize(String topic, T data) {
        if (data == null) {
            return null;
        }
        return data.toByteArray();
    }
}
