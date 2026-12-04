package kz.kaspi.pricing.service;

import kz.kaspi.models.constant.KaspiPricingConstants;
import kz.kaspi.models.dto.SplitDetail;
import kz.kaspi.models.enums.SplitStatus;
import kz.kaspi.models.util.KaspiMoneyUtil;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Калькулятор разбиения суммы операции (Split-Transaction) при достижении месячного лимита бонусов.
 */
@Component
public class SplitTransactionCalculator {

    /**
     * Формирует детализацию сплита по исходной сумме, ставке бонуса и фактически начисленным бонусам.
     */
    public SplitDetail calculate(
            BigDecimal totalAmount,
            BigDecimal bonusRate,
            BigDecimal awardedBonuses,
            SplitStatus splitStatus
    ) {
        BigDecimal normalizedAmount = KaspiMoneyUtil.roundMoney(totalAmount);

        if (splitStatus == null || splitStatus == SplitStatus.NO_PROMO || splitStatus == SplitStatus.LIMIT_REACHED_ZERO_BONUS) {
            return SplitDetail.fullyExceeded(normalizedAmount);
        }

        if (splitStatus == SplitStatus.FULL_AWARDED) {
            return SplitDetail.noSplit(normalizedAmount, KaspiMoneyUtil.roundBonuses(awardedBonuses));
        }

        if (bonusRate == null || bonusRate.compareTo(BigDecimal.ZERO) <= 0
                || awardedBonuses == null || awardedBonuses.compareTo(BigDecimal.ZERO) <= 0) {
            return SplitDetail.fullyExceeded(normalizedAmount);
        }

        BigDecimal eligibleAmount = awardedBonuses
                .divide(bonusRate, KaspiPricingConstants.MONEY_SCALE, KaspiPricingConstants.DEFAULT_ROUNDING_MODE);

        if (eligibleAmount.compareTo(normalizedAmount) > 0) {
            eligibleAmount = normalizedAmount;
        }

        BigDecimal excessAmount = KaspiMoneyUtil.roundMoney(normalizedAmount.subtract(eligibleAmount));
        return new SplitDetail(eligibleAmount, excessAmount, KaspiMoneyUtil.roundBonuses(awardedBonuses));
    }
}
