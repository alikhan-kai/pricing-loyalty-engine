package kz.kaspi.pricing.service;

import kz.kaspi.models.dto.SplitDetail;
import kz.kaspi.models.enums.SplitStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тестирование калькулятора сплит-транзакций SplitTransactionCalculator")
class SplitTransactionCalculatorTest {

    private SplitTransactionCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new SplitTransactionCalculator();
    }

    @Test
    @DisplayName("Сплит транзакции 100 000 KZT при остатке лимита 300 бонусов и ставке 5%")
    void testSplitTransactionCalculation() {
        BigDecimal amount = new BigDecimal("100000.00");
        BigDecimal bonusRate = new BigDecimal("0.05");
        BigDecimal awardedBonuses = new BigDecimal("300");

        SplitDetail detail = calculator.calculate(amount, bonusRate, awardedBonuses, SplitStatus.SPLIT_TRANSACTION);

        assertTrue(detail.isSplit());
        assertEquals(new BigDecimal("6000.00"), detail.eligibleAmount());
        assertEquals(new BigDecimal("94000.00"), detail.excessAmount());
        assertEquals(new BigDecimal("300"), detail.eligibleBonuses());
        assertEquals(new BigDecimal("100000.00"), detail.totalAmount());
    }

    @Test
    @DisplayName("Полное начисление бонусов без сплита при достаточном лимите")
    void testFullAwardedNoSplit() {
        BigDecimal amount = new BigDecimal("50000.00");
        BigDecimal bonusRate = new BigDecimal("0.05");
        BigDecimal awardedBonuses = new BigDecimal("2500");

        SplitDetail detail = calculator.calculate(amount, bonusRate, awardedBonuses, SplitStatus.FULL_AWARDED);

        assertFalse(detail.isSplit());
        assertEquals(new BigDecimal("50000.00"), detail.eligibleAmount());
        assertEquals(BigDecimal.ZERO, detail.excessAmount());
        assertEquals(new BigDecimal("2500"), detail.eligibleBonuses());
    }

    @Test
    @DisplayName("Нулевое начисление при полностью исчерпанном месячном лимите")
    void testLimitReachedZeroBonus() {
        BigDecimal amount = new BigDecimal("40000.00");

        SplitDetail detail = calculator.calculate(amount, new BigDecimal("0.10"), BigDecimal.ZERO, SplitStatus.LIMIT_REACHED_ZERO_BONUS);

        assertTrue(detail.isSplit());
        assertEquals(BigDecimal.ZERO, detail.eligibleAmount());
        assertEquals(new BigDecimal("40000.00"), detail.excessAmount());
        assertEquals(BigDecimal.ZERO, detail.eligibleBonuses());
    }
}
