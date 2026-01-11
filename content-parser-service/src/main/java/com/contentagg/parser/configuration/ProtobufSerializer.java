package com.contentagg.parser.configuration;

import com.google.protobuf.GeneratedMessageV3;
import org.apache.kafka.common.serialization.Serializer;

import java.util.Map;

/**
 * Custom Protobuf Serializer that doesn't require Schema Registry
 * Uses the built-in Protobuf.toByteArray() method
 */
public class ProtobufSerializer implements Serializer<GeneratedMessageV3> {

    @Override
    public void configure(Map<String, ?> configs, boolean isKey) {
        // No configuration needed
    }

    @Override
    public byte[] serialize(String topic, GeneratedMessageV3 data) {
        if (data == null) {
            return null;
        }
        return data.toByteArray();
    }

    @Override
    public void close() {
        // No resources to close
    }
}
