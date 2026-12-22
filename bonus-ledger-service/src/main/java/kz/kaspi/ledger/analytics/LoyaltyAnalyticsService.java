package kz.kaspi.ledger.analytics;

import kz.kaspi.models.enums.SplitStatus;
import kz.kaspi.models.event.PricingLedgerEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

/**
 * Реактивный сервис потоковой индексации финансовых событий в Elasticsearch.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoyaltyAnalyticsService {

    private final PricingAnalyticsRepository analyticsRepository;

    public Mono<PricingAnalyticsDocument> indexEvent(PricingLedgerEvent event) {
        PricingAnalyticsDocument document = toDocument(event);
        return analyticsRepository.save(document)
                .doOnSuccess(saved -> log.debug("Indexed analytics doc in Elasticsearch: txId={}", event.transactionId()))
                .doOnError(err -> log.error("Elasticsearch indexing failed: txId={}", event.transactionId(), err));
    }

    /**
     * Рассчитывает сводку сгорания бонусного бюджета по коду маркетинговой кампании.
     */
    public Mono<CampaignBurnRateSummary> calculateCampaignBurnRate(String campaignCode) {
        return analyticsRepository.findByCampaignCode(campaignCode)
                .collectList()
                .map(docs -> {
                    BigDecimal totalVolume = docs.stream()
                            .map(PricingAnalyticsDocument::getAmount)
                            .filter(a -> a != null)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    BigDecimal totalBonuses = docs.stream()
                            .map(PricingAnalyticsDocument::getAwardedBonuses)
                            .filter(b -> b != null)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    long limitImpacted = docs.stream()
                            .filter(d -> SplitStatus.SPLIT_TRANSACTION.name().equals(d.getSplitStatus())
                                    || SplitStatus.LIMIT_REACHED_ZERO_BONUS.name().equals(d.getSplitStatus()))
                            .count();

                    return new CampaignBurnRateSummary(
                            campaignCode,
                            docs.size(),
                            totalVolume,
                            totalBonuses,
                            limitImpacted
                    );
                });
    }

    PricingAnalyticsDocument toDocument(PricingLedgerEvent event) {
        return PricingAnalyticsDocument.builder()
                .transactionId(event.transactionId().toString())
                .userId(event.userId())
                .merchantId(event.merchantId())
                .amount(event.amount())
                .commissionAmount(event.merchantCommissionAmount())
                .awardedBonuses(event.awardedBonuses())
                .paymentMethod(event.paymentMethod() != null ? event.paymentMethod().name() : null)
                .category(event.category() != null ? event.category().name() : null)
                .city(event.city())
                .splitStatus(event.splitStatus() != null ? event.splitStatus().name() : null)
                .campaignCode(event.appliedCampaignCode())
                .occurredAt(event.occurredAt())
                .traceId(event.traceId())
                .build();
    }
}
