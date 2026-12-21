package kz.kaspi.pricing.service;

import kz.kaspi.models.constant.KaspiPricingConstants;
import kz.kaspi.models.dto.EvaluatePricingRequest;
import kz.kaspi.models.dto.EvaluatePricingResponse;
import kz.kaspi.models.dto.SplitDetail;
import kz.kaspi.models.enums.SplitStatus;
import kz.kaspi.models.event.PricingLedgerEvent;
import kz.kaspi.models.util.KaspiMoneyUtil;
import kz.kaspi.pricing.exception.PricingEvaluationException;
import kz.kaspi.pricing.filter.TraceIdWebFilter;
import kz.kaspi.pricing.metrics.PricingMetricsRecorder;
import kz.kaspi.pricing.model.MerchantProfile;
import kz.kaspi.pricing.producer.PricingEventProducer;
import kz.kaspi.pricing.rule.RuleEngineService;
import kz.kaspi.pricing.rule.RuleEvaluationResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Основной реактивный пайплайн расчета комиссий мерчанта и персонализированных бонусов клиента (SLA < 15ms).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PricingEvaluationService {

    private final MerchantProfileService merchantProfileService;
    private final RuleEngineService ruleEngineService;
    private final BonusReservationService bonusReservationService;
    private final SplitTransactionCalculator splitTransactionCalculator;
    private final PricingEventProducer pricingEventProducer;
    private final PricingMetricsRecorder metricsRecorder;

    public Mono<EvaluatePricingResponse> evaluate(EvaluatePricingRequest request) {
        return Mono.deferContextual(ctx -> {
            String traceId = ctx.getOrDefault(TraceIdWebFilter.TRACE_ID_KEY, UUID.randomUUID().toString());
            return evaluateInternal(request, traceId);
        });
    }

    private Mono<EvaluatePricingResponse> evaluateInternal(EvaluatePricingRequest request, String traceId) {
        long startNanos = System.nanoTime();
        Mono<MerchantProfile> profileMono = merchantProfileService.getProfile(request.merchantId(), request.category());
        Mono<RuleEvaluationResult> ruleMono = Mono.fromSupplier(() -> ruleEngineService.evaluate(request));

        return Mono.zip(profileMono, ruleMono)
                .flatMap(tuple -> {
                    MerchantProfile profile = tuple.getT1();
                    RuleEvaluationResult ruleResult = tuple.getT2();

                    if (!profile.active()) {
                        return Mono.error(new PricingEvaluationException(
                                "MERCHANT_INACTIVE",
                                "Merchant " + profile.merchantId() + " is not active for acquiring"
                        ));
                    }

                    BigDecimal commissionRate = profile.resolveEffectiveCommissionRate(request.paymentMethod());
                    BigDecimal commissionAmount = KaspiMoneyUtil.calculatePercentage(request.amount(), commissionRate);
                    BigDecimal payoutAmount = KaspiMoneyUtil.calculateNetPayout(request.amount(), commissionAmount);

                    // Во время рассрочки Kaspi Жұма 0-0-24 (KASPI_KREDIT) бонусы клиенту не начисляются
                    BigDecimal effectiveBonusRate = request.hasInstallment() && request.installmentMonths() >= 12
                            ? BigDecimal.ZERO
                            : ruleResult.bonusRate();

                    BigDecimal potentialBonuses = effectiveBonusRate.compareTo(BigDecimal.ZERO) > 0
                            ? KaspiMoneyUtil.roundBonuses(request.amount().multiply(effectiveBonusRate))
                            : BigDecimal.ZERO;

                    Mono<BonusReservationService.ReservationResult> reservationMono = potentialBonuses.compareTo(BigDecimal.ZERO) > 0
                            ? bonusReservationService.reserveBonuses(request.userId(), potentialBonuses)
                            : Mono.just(new BonusReservationService.ReservationResult(
                                    BigDecimal.ZERO,
                                    KaspiPricingConstants.MONTHLY_BONUS_CAP,
                                    SplitStatus.NO_PROMO
                            ));

                    return reservationMono.map(reservation -> {
                        SplitDetail splitDetail = splitTransactionCalculator.calculate(
                                request.amount(),
                                effectiveBonusRate,
                                reservation.awardedBonuses(),
                                reservation.splitStatus()
                        );

                        return new EvaluatePricingResponse(
                                request.transactionId(),
                                KaspiMoneyUtil.roundMoney(request.amount()),
                                commissionRate,
                                commissionAmount,
                                payoutAmount,
                                effectiveBonusRate,
                                reservation.awardedBonuses(),
                                reservation.remainingLimit(),
                                reservation.splitStatus(),
                                splitDetail,
                                ruleResult.campaignCode(),
                                Instant.now()
                        );
                    });
                })
                .doOnSuccess(response -> {
                    metricsRecorder.recordEvaluationLatency(
                            Duration.ofNanos(System.nanoTime() - startNanos),
                            request.paymentMethod()
                    );
                    if (response != null) {
                        metricsRecorder.incrementSplitCounter(response.splitStatus());
                    }
                    publishEventAsync(request, response, traceId);
                });
    }

    private void publishEventAsync(EvaluatePricingRequest request, EvaluatePricingResponse response, String traceId) {
        if (response == null) {
            return;
        }
        PricingLedgerEvent event = PricingLedgerEvent.of(request, response, traceId);
        pricingEventProducer.sendPricingEvent(event)
                .subscribe(
                        null,
                        error -> log.error("Async Kafka publish failed for txId={}, traceId={}", request.transactionId(), traceId, error)
                );
    }
}
