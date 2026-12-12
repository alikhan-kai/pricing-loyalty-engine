package kz.kaspi.ledger.analytics;

import kz.kaspi.models.enums.MerchantCategory;
import kz.kaspi.models.enums.PaymentMethod;
import kz.kaspi.models.enums.SplitStatus;
import kz.kaspi.models.event.PricingLedgerEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@DisplayName("Тестирование сервиса аналитики LoyaltyAnalyticsService")
class LoyaltyAnalyticsServiceTest {

    private PricingAnalyticsRepository analyticsRepository;
    private LoyaltyAnalyticsService analyticsService;

    @BeforeEach
    void setUp() {
        analyticsRepository = Mockito.mock(PricingAnalyticsRepository.class);
        analyticsService = new LoyaltyAnalyticsService(analyticsRepository);
    }

    @Test
    @DisplayName("Корректный маппинг и реактивное сохранение документа в Elasticsearch")
    void testIndexEvent() {
        UUID txId = UUID.randomUUID();
        PricingLedgerEvent event = new PricingLedgerEvent(
                txId,
                5001L,
                8001L,
                new BigDecimal("120000.00"),
                new BigDecimal("1140.00"),
                new BigDecimal("118860.00"),
                new BigDecimal("6000"),
                PaymentMethod.KASPI_QR_GOLD,
                MerchantCategory.ELECTRONICS,
                "Shymkent",
                SplitStatus.FULL_AWARDED,
                "KASPI_JUMA",
                Instant.now(),
                "trace-es-001"
        );

        when(analyticsRepository.save(any(PricingAnalyticsDocument.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(analyticsService.indexEvent(event))
                .assertNext(doc -> {
                    assertEquals(txId.toString(), doc.getTransactionId());
                    assertEquals("Shymkent", doc.getCity());
                    assertEquals("ELECTRONICS", doc.getCategory());
                    assertEquals("KASPI_JUMA", doc.getCampaignCode());
                    assertEquals(new BigDecimal("6000"), doc.getAwardedBonuses());
                })
                .verifyComplete();
    }
}
