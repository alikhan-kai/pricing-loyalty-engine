package kz.kaspi.ledger.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import kz.kaspi.ledger.analytics.LoyaltyAnalyticsService;
import kz.kaspi.ledger.analytics.PricingAnalyticsDocument;
import kz.kaspi.ledger.metrics.LedgerMetricsRecorder;
import kz.kaspi.ledger.producer.DeadLetterProducer;
import kz.kaspi.ledger.service.DoubleEntryLedgerService;
import kz.kaspi.models.enums.MerchantCategory;
import kz.kaspi.models.enums.PaymentMethod;
import kz.kaspi.models.enums.SplitStatus;
import kz.kaspi.models.event.PricingLedgerEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;
import reactor.kafka.receiver.KafkaReceiver;
import reactor.kafka.receiver.ReceiverOffset;
import reactor.kafka.receiver.ReceiverRecord;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@DisplayName("Тестирование реактивного консьюмера PricingEventConsumer")
class PricingEventConsumerTest {

    private ObjectMapper objectMapper;
    private DoubleEntryLedgerService ledgerService;
    private LoyaltyAnalyticsService analyticsService;
    private DeadLetterProducer deadLetterProducer;
    private LedgerMetricsRecorder metricsRecorder;
    private PricingEventConsumer consumer;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        ledgerService = Mockito.mock(DoubleEntryLedgerService.class);
        analyticsService = Mockito.mock(LoyaltyAnalyticsService.class);
        deadLetterProducer = Mockito.mock(DeadLetterProducer.class);
        metricsRecorder = Mockito.mock(LedgerMetricsRecorder.class);
        KafkaReceiver<String, String> receiver = Mockito.mock(KafkaReceiver.class);

        consumer = new PricingEventConsumer(receiver, objectMapper, ledgerService, analyticsService, deadLetterProducer, metricsRecorder);
    }

    @Test
    @DisplayName("Успешная обработка валидного события вызывает леджер, аналитику и коммит оффсета")
    @SuppressWarnings("unchecked")
    void testValidEventProcessedAndAcknowledged() throws Exception {
        PricingLedgerEvent event = new PricingLedgerEvent(
                UUID.randomUUID(),
                100L,
                200L,
                new BigDecimal("10000.00"),
                new BigDecimal("95.00"),
                new BigDecimal("9905.00"),
                new BigDecimal("500"),
                PaymentMethod.KASPI_QR_GOLD,
                MerchantCategory.ELECTRONICS,
                "Almaty",
                SplitStatus.FULL_AWARDED,
                "KASPI_JUMA",
                Instant.now(),
                "trace-1"
        );
        String json = objectMapper.writeValueAsString(event);

        ReceiverRecord<String, String> record = Mockito.mock(ReceiverRecord.class);
        ReceiverOffset offset = Mockito.mock(ReceiverOffset.class);
        when(record.value()).thenReturn(json);
        when(record.receiverOffset()).thenReturn(offset);
        when(ledgerService.recordTransaction(any())).thenReturn(Mono.empty());
        when(analyticsService.indexEvent(any())).thenReturn(Mono.just(new PricingAnalyticsDocument()));

        StepVerifier.create(consumer.processRecord(record))
                .verifyComplete();

        verify(ledgerService).recordTransaction(any(PricingLedgerEvent.class));
        verify(analyticsService).indexEvent(any(PricingLedgerEvent.class));
        verify(offset).acknowledge();
        verifyNoInteractions(deadLetterProducer);
    }

    @Test
    @DisplayName("Битый JSON отправляется в DeadLetterProducer без остановки потока")
    @SuppressWarnings("unchecked")
    void testMalformedPayloadRoutedToDlq() {
        ReceiverRecord<String, String> record = Mockito.mock(ReceiverRecord.class);
        ReceiverOffset offset = Mockito.mock(ReceiverOffset.class);
        when(record.key()).thenReturn("bad-key");
        when(record.value()).thenReturn("{invalid-json");
        when(record.offset()).thenReturn(42L);
        when(record.receiverOffset()).thenReturn(offset);
        when(deadLetterProducer.sendToDlq(eq("bad-key"), eq("{invalid-json"), any())).thenReturn(Mono.empty());

        StepVerifier.create(consumer.processRecord(record))
                .verifyComplete();

        verify(deadLetterProducer).sendToDlq(eq("bad-key"), eq("{invalid-json"), any());
        verify(offset).acknowledge();
        verifyNoInteractions(ledgerService);
    }
}
