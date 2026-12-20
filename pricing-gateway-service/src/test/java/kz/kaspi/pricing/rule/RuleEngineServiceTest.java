package kz.kaspi.pricing.rule;

import kz.kaspi.models.constant.KaspiPricingConstants;
import kz.kaspi.models.dto.EvaluatePricingRequest;
import kz.kaspi.models.enums.MerchantCategory;
import kz.kaspi.models.enums.PaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тестирование движка правил лояльности RuleEngineService")
class RuleEngineServiceTest {

    private RuleEngineService ruleEngineService;

    @BeforeEach
    void setUp() {
        ruleEngineService = new RuleEngineService(new MvelRuleCompiler());
    }

    @Test
    @DisplayName("Выбор наиболее приоритетного активного правила среди нескольких подходящих")
    void testSelectsHighestPriorityActiveRule() {
        DynamicRule basePromo = new DynamicRule(
                1L,
                KaspiPricingConstants.CAMPAIGN_BASE_PROMO,
                "amount >= 1000",
                new BigDecimal("0.01"),
                10,
                true
        );
        DynamicRule jumaPromo = new DynamicRule(
                2L,
                KaspiPricingConstants.CAMPAIGN_KASPI_JUMA,
                "category == kz.kaspi.models.enums.MerchantCategory.ELECTRONICS && amount >= 100000",
                new BigDecimal("0.10"),
                100,
                true
        );
        DynamicRule inactiveHigherRule = new DynamicRule(
                3L,
                "EXPIRED_CAMPAIGN",
                "amount >= 1000",
                new BigDecimal("0.20"),
                200,
                false
        );

        ruleEngineService.updateRules(List.of(basePromo, jumaPromo, inactiveHigherRule));

        EvaluatePricingRequest request = new EvaluatePricingRequest(
                UUID.randomUUID(),
                101L,
                501L,
                new BigDecimal("150000.00"),
                PaymentMethod.KASPI_QR_GOLD,
                MerchantCategory.ELECTRONICS,
                "Almaty",
                0,
                Instant.now()
        );

        RuleEvaluationResult result = ruleEngineService.evaluate(request);

        assertTrue(result.hasBonus());
        assertEquals(KaspiPricingConstants.CAMPAIGN_KASPI_JUMA, result.campaignCode());
        assertEquals(new BigDecimal("0.10"), result.bonusRate());
        assertEquals(2L, result.matchedRuleId());
    }

    @Test
    @DisplayName("Возврат NO_PROMO если активных правил нет")
    void testReturnsNoPromoWhenEmpty() {
        EvaluatePricingRequest request = new EvaluatePricingRequest(
                UUID.randomUUID(),
                102L,
                502L,
                new BigDecimal("5000.00"),
                PaymentMethod.KASPI_QR_GOLD,
                MerchantCategory.GROCERY,
                "Astana",
                0,
                Instant.now()
        );

        RuleEvaluationResult result = ruleEngineService.evaluate(request);

        assertFalse(result.hasBonus());
        assertNull(result.campaignCode());
        assertEquals(BigDecimal.ZERO, result.bonusRate());
    }

    @Test
    @DisplayName("Горячее обновление и деактивация правила через upsertRule")
    void testUpsertAndDeactivateRule() {
        DynamicRule initial = new DynamicRule(
                10L,
                KaspiPricingConstants.CAMPAIGN_BASE_PROMO,
                "amount >= 1000",
                new BigDecimal("0.01"),
                10,
                true
        );
        ruleEngineService.upsertRule(initial);

        EvaluatePricingRequest request = new EvaluatePricingRequest(
                UUID.randomUUID(),
                105L,
                505L,
                new BigDecimal("5000.00"),
                PaymentMethod.KASPI_QR_GOLD,
                MerchantCategory.GROCERY,
                "Almaty",
                0,
                Instant.now()
        );

        assertEquals(new BigDecimal("0.01"), ruleEngineService.evaluate(request).bonusRate());

        DynamicRule upgraded = new DynamicRule(
                10L,
                KaspiPricingConstants.CAMPAIGN_BASE_PROMO,
                "amount >= 1000",
                new BigDecimal("0.05"),
                10,
                true
        );
        ruleEngineService.upsertRule(upgraded);
        assertEquals(new BigDecimal("0.05"), ruleEngineService.evaluate(request).bonusRate());

        DynamicRule disabled = new DynamicRule(
                10L,
                KaspiPricingConstants.CAMPAIGN_BASE_PROMO,
                "amount >= 1000",
                new BigDecimal("0.05"),
                10,
                false
        );
        ruleEngineService.upsertRule(disabled);
        assertFalse(ruleEngineService.evaluate(request).hasBonus());
    }
}
