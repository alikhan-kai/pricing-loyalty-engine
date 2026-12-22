package kz.kaspi.ledger.analytics;

import java.math.BigDecimal;

/**
 * Сводка сгорания маркетингового бюджета (Burn Rate) по рекламной кампании.
 */
public record CampaignBurnRateSummary(
        String campaignCode,
        long transactionsCount,
        BigDecimal totalGrossVolume,
        BigDecimal totalBonusesAwarded,
        long limitImpactedCount
) {
}
