package kz.kaspi.pricing.service;

import kz.kaspi.models.constant.KaspiPricingConstants;
import kz.kaspi.models.dto.EvaluatePricingRequest;
import kz.kaspi.models.enums.MerchantCategory;
import kz.kaspi.models.enums.PaymentMethod;
import kz.kaspi.models.enums.SplitStatus;
import kz.kaspi.pricing.exception.PricingEvaluationException;
import kz.kaspi.pricing.metrics.PricingMetricsRecorder;
import kz.kaspi.pricing.model.MerchantProfile;
import kz.kaspi.pricing.producer.PricingEventProducer;
import kz.kaspi.pricing.rule.RuleEngineService;
import kz.kaspi.pricing.rule.RuleEvaluationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@DisplayName("Тестирование полного реактивного пайплайна PricingEvaluationService")
class PricingEvaluationServiceTest {

    private MerchantProfileService merchantProfileService;
    private RuleEngineService ruleEngineService;
    private BonusReservationService bonusReservationService;
    private PricingEventProducer pricingEventProducer;
    private PricingMetricsRecorder metricsRecorder;
    private PricingEvaluationService service;

    @BeforeEach
    void setUp() {
        merchantProfileService = Mockito.mock(MerchantProfileService.class);
        ruleEngineService = Mockito.mock(RuleEngineService.class);
        bonusReservationService = Mockito.mock(BonusReservationService.class);
        pricingEventProducer = Mockito.mock(PricingEventProducer.class);
        metricsRecorder = Mockito.mock(PricingMetricsRecorder.class);

        when(pricingEventProducer.sendPricingEvent(any())).thenReturn(Mono.empty());

        service = new PricingEvaluationService(
                merchantProfileService,
                ruleEngineService,
                bonusReservationService,
                new SplitTransactionCalculator(),
                pricingEventProducer,
                metricsRecorder
        );
    }

    @Test
    @DisplayName("Успешный расчет сплит-транзакции и Net Settlement мерчанта")
    void testEvaluateSplitTransaction() {
        EvaluatePricingRequest request = new EvaluatePricingRequest(
                UUID.randomUUID(),
                1001L,
                5001L,
                new BigDecimal("100000.00"),
                PaymentMethod.KASPI_QR_GOLD,
                MerchantCategory.ELECTRONICS,
                "Almaty",
                0,
                Instant.now()
        );

        when(merchantProfileService.getProfile(5001L, MerchantCategory.ELECTRONICS))
                .thenReturn(Mono.just(MerchantProfile.ofDefault(5001L, "Technodom", MerchantCategory.ELECTRONICS)));
        when(ruleEngineService.evaluate(request))
                .thenReturn(new RuleEvaluationResult(KaspiPricingConstants.CAMPAIGN_KASPI_JUMA, new BigDecimal("0.05"), 1L));
        when(bonusReservationService.reserveBonuses(1001L, new BigDecimal("5000")))
                .thenReturn(Mono.just(new BonusReservationService.ReservationResult(
                        new BigDecimal("300"),
                        BigDecimal.ZERO,
                        SplitStatus.SPLIT_TRANSACTION
                )));

        StepVerifier.create(service.evaluate(request))
                .assertNext(resp -> {
                    assertEquals(new BigDecimal("950.00"), resp.merchantCommissionAmount());
                    assertEquals(new BigDecimal("99050.00"), resp.merchantPayoutAmount());
                    assertEquals(new BigDecimal("300"), resp.awardedBonuses());
                    assertEquals(SplitStatus.SPLIT_TRANSACTION, resp.splitStatus());
                    assertEquals(new BigDecimal("6000.00"), resp.splitDetail().eligibleAmount());
                    assertEquals(new BigDecimal("94000.00"), resp.splitDetail().excessAmount());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Рассрочка Kaspi Жұма 0-0-24 (24 мес) не начисляет бонусы клиенту")
    void testZeroBonusFor24MonthInstallment() {
        EvaluatePricingRequest request = new EvaluatePricingRequest(
                UUID.randomUUID(),
                1002L,
                5002L,
                new BigDecimal("200000.00"),
                PaymentMethod.KASPI_KREDIT,
                MerchantCategory.ELECTRONICS,
                "Astana",
                24,
                Instant.now()
        );

        when(merchantProfileService.getProfile(5002L, MerchantCategory.ELECTRONICS))
                .thenReturn(Mono.just(MerchantProfile.ofDefault(5002L, "Sulpak", MerchantCategory.ELECTRONICS)));
        when(ruleEngineService.evaluate(request))
                .thenReturn(new RuleEvaluationResult(KaspiPricingConstants.CAMPAIGN_KASPI_JUMA, new BigDecimal("0.10"), 1L));

        StepVerifier.create(service.evaluate(request))
                .assertNext(resp -> {
                    assertEquals(BigDecimal.ZERO, resp.awardedBonuses());
                    assertEquals(BigDecimal.ZERO, resp.clientBonusRate());
                    assertEquals(SplitStatus.NO_PROMO, resp.splitStatus());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Отклонение операции при неактивном мерчанте с PricingEvaluationException")
    void testInactiveMerchantRejected() {
        EvaluatePricingRequest request = new EvaluatePricingRequest(
                UUID.randomUUID(),
                1003L,
                5003L,
                new BigDecimal("15000.00"),
                PaymentMethod.KASPI_QR_GOLD,
                MerchantCategory.GROCERY,
                "Almaty",
                0,
                Instant.now()
        );

        MerchantProfile blocked = new MerchantProfile(5003L, "Blocked Shop", MerchantCategory.GROCERY, null, false);
        when(merchantProfileService.getProfile(5003L, MerchantCategory.GROCERY)).thenReturn(Mono.just(blocked));
        when(ruleEngineService.evaluate(request)).thenReturn(RuleEvaluationResult.noPromo());

        StepVerifier.create(service.evaluate(request))
                .expectErrorSatisfies(err -> {
                    assertInstanceOf(PricingEvaluationException.class, err);
                    assertEquals("MERCHANT_INACTIVE", ((PricingEvaluationException) err).getErrorCode());
                })
                .verify();
    }
}
