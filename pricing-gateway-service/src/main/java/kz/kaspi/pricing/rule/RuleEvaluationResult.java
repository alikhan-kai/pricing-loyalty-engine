package kz.kaspi.pricing.rule;

import java.math.BigDecimal;

/**
 * Результат сопоставления транзакции с маркетинговыми акциями.
 *
 * @param campaignCode   Код примененной акции (например, KASPI_JUMA, KASPI_RED_PLUS).
 * @param bonusRate      Примененная ставка бонуса клиента (например, 0.05).
 * @param matchedRuleId  Идентификатор сработавшего правила.
 */
public record RuleEvaluationResult(
        String campaignCode,
        BigDecimal bonusRate,
        Long matchedRuleId
) {
    public static RuleEvaluationResult noPromo() {
        return new RuleEvaluationResult(null, BigDecimal.ZERO, null);
    }

    public boolean hasBonus() {
        return bonusRate != null && bonusRate.compareTo(BigDecimal.ZERO) > 0;
    }
}
