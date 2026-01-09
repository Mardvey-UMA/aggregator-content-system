package com.contentagg.aggregator.configuration;

import com.contentagg.aggregator.dto.ParserMetricsEvent;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.HashMap;
import java.util.Map;

/**
 * Kafka producer configuration for sending parser metrics.
 * All topic names come from application.yaml - NO HARDCODED TOPICS!
 */
@Configuration
public class KafkaProducerConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaProducerConfig.class);

    @Value("${kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${kafka.topics.metrics-parser}")
    private String metricsParserTopic;

    @Value("${kafka.producer.acks}")
    private String acks;

    @Value("${kafka.producer.retries}")
    private Integer retries;

    @Value("${kafka.producer.properties.max.in.flight.requests.per.connection}")
    private Integer maxInFlight;

    @Value("${kafka.producer.properties.enable.idempotence}")
    private Boolean idempotence;

    @Value("${kafka.producer.properties.request.timeout.ms}")
    private Integer requestTimeout;

    @Value("${kafka.producer.properties.delivery.timeout.ms}")
    private Integer deliveryTimeout;

    /**
     * Bean for the metrics.parser topic name (can be @Autowired in services).
     */
    @Bean(name = "metricsParserTopic")
    public String metricsParserTopic() {
        return metricsParserTopic;
    }

    /**
     * Producer factory for ParserMetricsEvent with JSON serialization.
     */
    @Bean
    public ProducerFactory<String, ParserMetricsEvent> producerFactory() {
        Map<String, Object> config = new HashMap<>();
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        config.put(ProducerConfig.ACKS_CONFIG, acks);
        config.put(ProducerConfig.RETRIES_CONFIG, retries);
        config.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, maxInFlight);
        config.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, idempotence);
        config.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, requestTimeout);
        config.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, deliveryTimeout);

        log.info("Kafka producer configured: bootstrapServers={}, metricsTopic={}",
                bootstrapServers, metricsParserTopic);

        return new DefaultKafkaProducerFactory<>(config);
    }

    /**
     * Kafka template for sending ParserMetricsEvent messages.
     */
    @Bean
    public KafkaTemplate<String, ParserMetricsEvent> kafkaTemplate() {
        return new KafkaTemplate<>(producerFactory());
    }
}
