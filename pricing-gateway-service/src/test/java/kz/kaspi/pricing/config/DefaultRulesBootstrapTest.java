package kz.kaspi.pricing.config;

import kz.kaspi.models.constant.KaspiPricingConstants;
import kz.kaspi.models.dto.EvaluatePricingRequest;
import kz.kaspi.models.enums.MerchantCategory;
import kz.kaspi.models.enums.PaymentMethod;
import kz.kaspi.pricing.rule.MvelRuleCompiler;
import kz.kaspi.pricing.rule.RuleEngineService;
import kz.kaspi.pricing.rule.RuleEvaluationResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Тестирование начальной загрузки промо-правил DefaultRulesBootstrap")
class DefaultRulesBootstrapTest {

    @Test
    @DisplayName("Базовые правила Kaspi Жұма, Red+ и Gold загружаются и корректно срабатывают")
    void testDefaultRulesLoadedAndMatched() {
        RuleEngineService ruleEngine = new RuleEngineService(new MvelRuleCompiler());
        DefaultRulesBootstrap bootstrap = new DefaultRulesBootstrap(ruleEngine);
        bootstrap.loadDefaultRules();

        EvaluatePricingRequest jumaRequest = new EvaluatePricingRequest(
                UUID.randomUUID(),
                1L,
                10L,
                new BigDecimal("180000.00"),
                PaymentMethod.KASPI_QR_GOLD,
                MerchantCategory.ELECTRONICS,
                "Almaty",
                0,
                Instant.now()
        );

        RuleEvaluationResult jumaResult = ruleEngine.evaluate(jumaRequest);
        assertTrue(jumaResult.hasBonus());
        assertEquals(KaspiPricingConstants.CAMPAIGN_KASPI_JUMA, jumaResult.campaignCode());
        assertEquals(new BigDecimal("0.10"), jumaResult.bonusRate());

        EvaluatePricingRequest redRequest = new EvaluatePricingRequest(
                UUID.randomUUID(),
                2L,
                20L,
                new BigDecimal("25000.00"),
                PaymentMethod.KASPI_RED_PLUS,
                MerchantCategory.CLOTHING,
                "Astana",
                3,
                Instant.now()
        );

        RuleEvaluationResult redResult = ruleEngine.evaluate(redRequest);
        assertEquals(KaspiPricingConstants.CAMPAIGN_KASPI_RED_PLUS, redResult.campaignCode());
        assertEquals(new BigDecimal("0.05"), redResult.bonusRate());
    }
}
