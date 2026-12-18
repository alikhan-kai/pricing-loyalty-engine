package kz.kaspi.models.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тестирование DTO контракта правил RuleRequestDto")
class RuleRequestDtoTest {

    @Test
    @DisplayName("Проверка положительной ставки бонуса")
    void testHasPositiveBonusRate() {
        RuleRequestDto promo = new RuleRequestDto(
                "KASPI_JUMA",
                "amount >= 100000",
                new BigDecimal("0.10"),
                100,
                true
        );
        RuleRequestDto zeroPromo = new RuleRequestDto(
                "ZERO_RULE",
                "amount > 0",
                BigDecimal.ZERO,
                1,
                true
        );

        assertTrue(promo.hasPositiveBonusRate());
        assertFalse(zeroPromo.hasPositiveBonusRate());
        assertEquals("KASPI_JUMA", promo.campaignCode());
    }
}
