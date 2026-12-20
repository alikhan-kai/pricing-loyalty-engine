package kz.kaspi.ledger.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import kz.kaspi.ledger.analytics.LoyaltyAnalyticsService;
import kz.kaspi.ledger.metrics.LedgerMetricsRecorder;
import kz.kaspi.ledger.producer.DeadLetterProducer;
import kz.kaspi.ledger.service.DoubleEntryLedgerService;
import kz.kaspi.models.event.PricingLedgerEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.Disposable;
import reactor.core.publisher.Mono;
import reactor.kafka.receiver.KafkaReceiver;
import reactor.kafka.receiver.ReceiverRecord;

/**
 * Реактивный консьюмер событий тарификации с контролем обратного давления (Backpressure).
 * Параллельно фиксирует проводки двойной записи в PostgreSQL (R2DBC) и индексирует метрики в Elasticsearch.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PricingEventConsumer {

    private static final int BACKPRESSURE_PREFETCH = 64;

    private final KafkaReceiver<String, String> kafkaReceiver;
    private final ObjectMapper objectMapper;
    private final DoubleEntryLedgerService doubleEntryLedgerService;
    private final LoyaltyAnalyticsService loyaltyAnalyticsService;
    private final DeadLetterProducer deadLetterProducer;
    private final LedgerMetricsRecorder metricsRecorder;

    private Disposable subscription;

    @PostConstruct
    public void startConsuming() {
        subscription = kafkaReceiver.receive()
                .limitRate(BACKPRESSURE_PREFETCH)
                .flatMap(this::processRecord)
                .subscribe(
                        null,
                        error -> log.error("Fatal error in PricingEventConsumer stream", error)
                );
    }

    Mono<Void> processRecord(ReceiverRecord<String, String> record) {
        return Mono.fromCallable(() -> objectMapper.readValue(record.value(), PricingLedgerEvent.class))
                .flatMap(event -> Mono.when(
                        doubleEntryLedgerService.recordTransaction(event),
                        loyaltyAnalyticsService.indexEvent(event).onErrorResume(err -> {
                            log.warn("Analytics indexing degraded for txId={}, ledger still committed", event.transactionId());
                            return Mono.empty();
                        })
                ))
                .doOnSuccess(ignored -> record.receiverOffset().acknowledge())
                .onErrorResume(err -> {
                    log.error("Failed to process Kafka record at offset={}, routing to DLQ", record.offset(), err);
                    metricsRecorder.incrementDlqEvents();
                    return deadLetterProducer.sendToDlq(record.key(), record.value(), err.getMessage())
                            .onErrorResume(dlqErr -> {
                                log.error("DLQ publish also failed at offset={}", record.offset(), dlqErr);
                                return Mono.empty();
                            })
                            .doFinally(signal -> record.receiverOffset().acknowledge());
                });
    }

    @PreDestroy
    public void stopConsuming() {
        if (subscription != null && !subscription.isDisposed()) {
            subscription.dispose();
        }
    }
}
