package kz.kaspi.models.dto;

import kz.kaspi.models.enums.MerchantCategory;
import kz.kaspi.models.enums.PaymentMethod;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тестирование контрактов EvaluatePricingRequest и SplitDetail")
class EvaluatePricingRequestTest {

    @Test
    @DisplayName("Проставление дефолтных значений timestamp и installmentMonths при null")
    void testDefaultsInCompactConstructor() {
        EvaluatePricingRequest request = new EvaluatePricingRequest(
                UUID.randomUUID(),
                10L,
                20L,
                new BigDecimal("150000.00"),
                PaymentMethod.KASPI_QR_GOLD,
                MerchantCategory.ELECTRONICS,
                "Almaty",
                null,
                null
        );

        assertNotNull(request.timestamp());
        assertEquals(0, request.installmentMonths());
        assertFalse(request.hasInstallment());
        assertTrue(request.isKaspiJumaEligible());
    }

    @Test
    @DisplayName("Проверка подсчета общей суммы и предикатов в SplitDetail")
    void testSplitDetailHelpers() {
        SplitDetail split = new SplitDetail(
                new BigDecimal("6000.00"),
                new BigDecimal("94000.00"),
                new BigDecimal("300")
        );

        assertTrue(split.isSplit());
        assertTrue(split.hasEligibleBonuses());
        assertEquals(new BigDecimal("100000.00"), split.totalAmount());
    }
}
