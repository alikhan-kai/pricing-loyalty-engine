package kz.kaspi.ledger.analytics;

import kz.kaspi.models.enums.MerchantCategory;
import kz.kaspi.models.enums.PaymentMethod;
import kz.kaspi.models.enums.SplitStatus;
import kz.kaspi.models.event.PricingLedgerEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Flux;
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

    @Test
    @DisplayName("Агрегация Burn Rate рекламной кампании по документам Elasticsearch")
    void testCalculateCampaignBurnRate() {
        PricingAnalyticsDocument doc1 = PricingAnalyticsDocument.builder()
                .transactionId("tx-1")
                .amount(new BigDecimal("100000.00"))
                .awardedBonuses(new BigDecimal("10000"))
                .splitStatus(SplitStatus.FULL_AWARDED.name())
                .campaignCode("KASPI_JUMA")
                .build();
        PricingAnalyticsDocument doc2 = PricingAnalyticsDocument.builder()
                .transactionId("tx-2")
                .amount(new BigDecimal("50000.00"))
                .awardedBonuses(new BigDecimal("300"))
                .splitStatus(SplitStatus.SPLIT_TRANSACTION.name())
                .campaignCode("KASPI_JUMA")
                .build();

        when(analyticsRepository.findByCampaignCode("KASPI_JUMA"))
                .thenReturn(Flux.just(doc1, doc2));

        StepVerifier.create(analyticsService.calculateCampaignBurnRate("KASPI_JUMA"))
                .assertNext(summary -> {
                    assertEquals("KASPI_JUMA", summary.campaignCode());
                    assertEquals(2L, summary.transactionsCount());
                    assertEquals(new BigDecimal("150000.00"), summary.totalGrossVolume());
                    assertEquals(new BigDecimal("10300"), summary.totalBonusesAwarded());
                    assertEquals(1L, summary.limitImpactedCount());
                })
                .verifyComplete();
    }
}
