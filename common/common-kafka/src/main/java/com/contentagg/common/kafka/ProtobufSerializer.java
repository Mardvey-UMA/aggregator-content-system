package com.contentagg.common.kafka;

import com.google.protobuf.MessageLite;
import org.apache.kafka.common.serialization.Serializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProtobufSerializer<T extends MessageLite> implements Serializer<T> {

    private static final Logger log = LoggerFactory.getLogger(ProtobufSerializer.class);

    @Override
    public byte[] serialize(String topic, T data) {
        if (data == null) {
            return null;
        }

        try {
            return data.toByteArray();
        } catch (Exception e) {
            log.error("Failed to serialize Protobuf message", e);
            throw new RuntimeException("Failed to serialize Protobuf message", e);
        }
    }
}
