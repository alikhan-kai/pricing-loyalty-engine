package kz.kaspi.ledger.config;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.kafka.receiver.KafkaReceiver;
import reactor.kafka.receiver.ReceiverOptions;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Конфигурация реактивного KafkaReceiver с ручным подтверждением оффсетов (at-least-once).
 */
@Configuration
public class KafkaConsumerConfig {

    @Value("${kaspi.ledger.kafka.bootstrap-servers:localhost:9092}")
    private String bootstrapServers;

    @Value("${kaspi.ledger.kafka.consumer-group-id:bonus-ledger-group}")
    private String consumerGroupId;

    @Value("${kaspi.ledger.kafka.pricing-events-topic:pricing-ledger-events}")
    private String pricingEventsTopic;

    @Bean
    public KafkaReceiver<String, String> pricingEventKafkaReceiver() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, consumerGroupId);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 250);

        ReceiverOptions<String, String> options = ReceiverOptions.<String, String>create(props)
                .subscription(Collections.singleton(pricingEventsTopic));

        return KafkaReceiver.create(options);
    }
}
