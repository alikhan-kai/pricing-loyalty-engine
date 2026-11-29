package kz.kaspi.pricing.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import kz.kaspi.models.constant.KaspiPricingConstants;
import kz.kaspi.models.event.PricingLedgerEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderRecord;

/**
 * Реактивный неблокирующий продюсер событий расчета тарифов и бонусов в Kafka.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PricingEventProducer {

    private final ObjectMapper objectMapper;
    private final KafkaSender<String, String> kafkaSender;

    public Mono<Void> sendPricingEvent(PricingLedgerEvent event) {
        return Mono.fromCallable(() -> objectMapper.writeValueAsString(event))
                .flatMap(jsonPayload -> {
                    String key = event.userId().toString();
                    ProducerRecord<String, String> producerRecord = new ProducerRecord<>(
                            KaspiPricingConstants.TOPIC_PRICING_LEDGER_EVENTS,
                            key,
                            jsonPayload
                    );
                    SenderRecord<String, String, String> senderRecord = SenderRecord.create(
                            producerRecord,
                            event.transactionId().toString()
                    );

                    return kafkaSender.send(Mono.just(senderRecord))
                            .next()
                            .doOnSuccess(r -> log.debug("Pricing event sent to Kafka: txId={}", event.transactionId()))
                            .doOnError(e -> log.error("Failed to send pricing event to Kafka: txId={}", event.transactionId(), e))
                            .then();
                });
    }
}
