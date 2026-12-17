package kz.kaspi.models.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тестирование тарифных ставок MerchantCategory и классификации PaymentMethod")
class MerchantCategoryTest {

    @Test
    @DisplayName("Корректное разрешение ставок эквайринга по способу оплаты")
    void testResolveCommissionRate() {
        assertEquals(new BigDecimal("0.0095"), MerchantCategory.ELECTRONICS.resolveCommissionRate(PaymentMethod.KASPI_QR_GOLD));
        assertEquals(new BigDecimal("0.085"), MerchantCategory.ELECTRONICS.resolveCommissionRate(PaymentMethod.KASPI_RED_PLUS));
        assertEquals(new BigDecimal("0.0130"), MerchantCategory.ELECTRONICS.resolveCommissionRate(PaymentMethod.OTHER_BANK_QR));
        assertEquals(new BigDecimal("0.130"), MerchantCategory.SERVICES.resolveCommissionRate(PaymentMethod.KASPI_KREDIT));
    }

    @Test
    @DisplayName("Классификация льготных категорий и повышенных комиссий")
    void testCategoryFlags() {
        assertTrue(MerchantCategory.GROCERY.isPreferentialCategory());
        assertTrue(MerchantCategory.PHARMACY.isPreferentialCategory());
        assertFalse(MerchantCategory.ELECTRONICS.isPreferentialCategory());
        assertTrue(MerchantCategory.SERVICES.isHighCommission());
        assertFalse(MerchantCategory.GROCERY.isHighCommission());
    }

    @Test
    @DisplayName("Классификация способов оплаты PaymentMethod")
    void testPaymentMethodFlags() {
        assertTrue(PaymentMethod.KASPI_QR_GOLD.isDebit());
        assertTrue(PaymentMethod.KASPI_RED_PLUS.isInstallment());
        assertTrue(PaymentMethod.KASPI_KREDIT.isInstallment());
        assertFalse(PaymentMethod.OTHER_BANK_QR.isKaspiInternal());
        assertTrue(PaymentMethod.KASPI_ALAQAN.isKaspiInternal());
    }
}
