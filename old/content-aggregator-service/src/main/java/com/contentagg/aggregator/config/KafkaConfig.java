package com.contentagg.aggregator.config;

import com.contentagg.common.api.RawContent;
import com.contentagg.common.api.UnifiedContent;
import com.contentagg.common.kafka.ProtobufDeserializer;
import com.contentagg.common.kafka.ProtobufSerializer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.ContainerProperties;

import java.util.HashMap;
import java.util.Map;

/**
 * Kafka configuration for consuming and producing messages.
 * Sets up Protobuf serialization/deserialization and manual acknowledgment mode.
 */
@Configuration
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${spring.kafka.consumer.group-id}")
    private String groupId;

    @Value("${spring.kafka.listener.concurrency:4}")
    private int concurrency;

    // ========== CONSUMER CONFIGURATION ==========

    /**
     * Consumer factory for RawContent messages with Protobuf deserialization.
     */
    @Bean
    public ConsumerFactory<String, RawContent> consumerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ProtobufDeserializer.class);
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 100);

        return new DefaultKafkaConsumerFactory<>(
                props,
                new StringDeserializer(),
                new ProtobufDeserializer<>(RawContent.parser())
        );
    }

    /**
     * Kafka listener container factory with manual acknowledgment mode.
     * Configures 4 concurrent consumers for parallel processing.
     */
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, RawContent> kafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, RawContent> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory());
        factory.setConcurrency(concurrency);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL);

        // Error handling - log and continue
        factory.setCommonErrorHandler(new org.springframework.kafka.listener.DefaultErrorHandler());

        return factory;
    }

    // ========== PRODUCER CONFIGURATION ==========

    /**
     * Producer factory for UnifiedContent messages with Protobuf serialization.
     */
    @Bean
    public ProducerFactory<String, UnifiedContent> producerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ProtobufSerializer.class);
        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.RETRIES_CONFIG, 3);
        props.put(ProducerConfig.LINGER_MS_CONFIG, 10);
        props.put(ProducerConfig.BATCH_SIZE_CONFIG, 16384);

        return new DefaultKafkaProducerFactory<>(
                props,
                new StringSerializer(),
                new ProtobufSerializer<>()
        );
    }

    /**
     * Kafka template for publishing UnifiedContent messages.
     */
    @Bean
    public KafkaTemplate<String, UnifiedContent> kafkaTemplate() {
        return new KafkaTemplate<>(producerFactory());
    }
}
