package kz.kaspi.ledger.producer;

import kz.kaspi.models.constant.KaspiPricingConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderRecord;

/**
 * Сервис маршрутизации невалидных или сбойных сообщений леджера в топик DLQ
 * без остановки основного реактивного конвейера.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeadLetterProducer {

    private final KafkaSender<String, String> dlqKafkaSender;

    public Mono<Void> sendToDlq(String key, String rawPayload, String reason) {
        ProducerRecord<String, String> record = new ProducerRecord<>(
                KaspiPricingConstants.TOPIC_PRICING_LEDGER_DLQ,
                key != null ? key : "unknown",
                rawPayload != null ? rawPayload : ""
        );
        SenderRecord<String, String, String> senderRecord = SenderRecord.create(record, reason);

        return dlqKafkaSender.send(Mono.just(senderRecord))
                .next()
                .doOnSuccess(r -> log.warn("Routed failed message to DLQ: key={}, reason={}", key, reason))
                .doOnError(err -> log.error("Failed to route message to DLQ: key={}", key, err))
                .then();
    }
}
