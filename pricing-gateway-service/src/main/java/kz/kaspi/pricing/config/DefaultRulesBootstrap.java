package kz.kaspi.pricing.config;

import jakarta.annotation.PostConstruct;
import kz.kaspi.models.constant.KaspiPricingConstants;
import kz.kaspi.pricing.rule.DynamicRule;
import kz.kaspi.pricing.rule.RuleEngineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Начальный загрузчик базовых промо-правил Kaspi при старте шлюза тарификации.
 * В дальнейшем правила обновляются горячо через Kafka топик rule-broadcast-events.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultRulesBootstrap {

    private final RuleEngineService ruleEngineService;

    @PostConstruct
    public void loadDefaultRules() {
        List<DynamicRule> defaults = List.of(
                new DynamicRule(
                        1L,
                        KaspiPricingConstants.CAMPAIGN_KASPI_JUMA,
                        "category == kz.kaspi.models.enums.MerchantCategory.ELECTRONICS && amount >= 100000",
                        new BigDecimal("0.10"),
                        100,
                        true
                ),
                new DynamicRule(
                        2L,
                        KaspiPricingConstants.CAMPAIGN_KASPI_RED_PLUS,
                        "paymentMethod == kz.kaspi.models.enums.PaymentMethod.KASPI_RED_PLUS && amount >= 10000",
                        new BigDecimal("0.05"),
                        50,
                        true
                ),
                new DynamicRule(
                        3L,
                        KaspiPricingConstants.CAMPAIGN_BASE_PROMO,
                        "paymentMethod == kz.kaspi.models.enums.PaymentMethod.KASPI_QR_GOLD && amount >= 1000",
                        new BigDecimal("0.005"),
                        10,
                        true
                )
        );
        ruleEngineService.updateRules(defaults);
        log.info("Loaded {} default Kaspi loyalty rules into MVEL engine", defaults.size());
    }
}
