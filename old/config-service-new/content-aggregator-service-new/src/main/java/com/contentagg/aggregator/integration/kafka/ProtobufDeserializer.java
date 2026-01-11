package com.contentagg.aggregator.integration.kafka;
import com.google.protobuf.Message;
import com.google.protobuf.Parser;
import org.apache.kafka.common.serialization.Deserializer;

public class ProtobufDeserializer<T extends Message> implements Deserializer<T> {
    private Parser<T> parser;
    
    public ProtobufDeserializer() {}
    
    public T deserialize(String topic, byte[] data) {
        try {
            return parser.parseFrom(data);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize", e);
        }
    }
    
    public void setParser(Parser<T> parser) {
        this.parser = parser;
    }
}
