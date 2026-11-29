package kz.kaspi.pricing.rule;

import kz.kaspi.models.enums.MerchantCategory;
import kz.kaspi.models.enums.PaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Тестирование байткод-компилятора правил MvelRuleCompiler")
class MvelRuleCompilerTest {

    private MvelRuleCompiler compiler;

    @BeforeEach
    void setUp() {
        compiler = new MvelRuleCompiler();
    }

    @Test
    @DisplayName("Проверка срабатывания условий акции Kaspi Red+")
    void testKaspiRedRuleCondition() {
        String ruleExpression = "paymentMethod == kz.kaspi.models.enums.PaymentMethod.KASPI_RED_PLUS && amount >= 10000";

        Map<String, Object> matchingContext = Map.of(
                "paymentMethod", PaymentMethod.KASPI_RED_PLUS,
                "amount", new BigDecimal("15000.00")
        );
        assertTrue(compiler.evaluateCondition(ruleExpression, matchingContext));

        Map<String, Object> nonMatchingContext = Map.of(
                "paymentMethod", PaymentMethod.KASPI_QR_GOLD,
                "amount", new BigDecimal("15000.00")
        );
        assertFalse(compiler.evaluateCondition(ruleExpression, nonMatchingContext));
    }

    @Test
    @DisplayName("Проверка условий акции Kaspi Жұма 0-0-24 в категории Электроника")
    void testKaspiJumaRuleCondition() {
        String ruleExpression = "category == kz.kaspi.models.enums.MerchantCategory.ELECTRONICS && amount >= 100000";

        Map<String, Object> matchingContext = Map.of(
                "category", MerchantCategory.ELECTRONICS,
                "amount", new BigDecimal("250000.00")
        );
        assertTrue(compiler.evaluateCondition(ruleExpression, matchingContext));

        Map<String, Object> nonMatchingContext = Map.of(
                "category", MerchantCategory.GROCERY,
                "amount", new BigDecimal("250000.00")
        );
        assertFalse(compiler.evaluateCondition(ruleExpression, nonMatchingContext));
    }
}
