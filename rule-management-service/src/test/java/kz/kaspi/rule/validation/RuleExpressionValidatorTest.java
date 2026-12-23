package kz.kaspi.rule.validation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Тестирование валидатора безопасности MVEL-выражений RuleExpressionValidator")
class RuleExpressionValidatorTest {

    private final RuleExpressionValidator validator = new RuleExpressionValidator();

    @Test
    @DisplayName("Корректное бизнес-выражение успешно проходит валидацию")
    void testValidExpressionAccepted() {
        assertDoesNotThrow(() ->
                validator.validate("category.name() == 'ELECTRONICS' && amount >= 100000"));
    }

    @Test
    @DisplayName("Пустое или слишком длинное выражение отклоняется")
    void testBlankOrTooLongExpressionRejected() {
        assertThrows(IllegalArgumentException.class, () -> validator.validate("   "));
        assertThrows(IllegalArgumentException.class, () -> validator.validate("a".repeat(600)));
    }

    @Test
    @DisplayName("Выражения с опасными системными вызовами блокируются")
    void testForbiddenTokensRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                validator.validate("Runtime.getRuntime().exec('whoami')"));
        assertThrows(IllegalArgumentException.class, () ->
                validator.validate("System.exit(0)"));
    }
}
