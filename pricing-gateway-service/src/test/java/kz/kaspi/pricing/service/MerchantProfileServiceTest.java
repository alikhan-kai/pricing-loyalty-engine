package kz.kaspi.pricing.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import kz.kaspi.models.enums.MerchantCategory;
import kz.kaspi.models.enums.PaymentMethod;
import kz.kaspi.pricing.model.MerchantProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тестирование L1-кэша профилей мерчантов MerchantProfileService")
class MerchantProfileServiceTest {

    private MerchantProfileService service;

    @BeforeEach
    void setUp() {
        Cache<Long, MerchantProfile> cache = Caffeine.newBuilder().maximumSize(100).build();
        service = new MerchantProfileService(cache);
    }

    @Test
    @DisplayName("Создание и кэширование дефолтного профиля при отсутствии в кэше")
    void testDefaultProfileFallback() {
        StepVerifier.create(service.getProfile(777L, MerchantCategory.ELECTRONICS))
                .assertNext(profile -> {
                    assertEquals(777L, profile.merchantId());
                    assertEquals(MerchantCategory.ELECTRONICS, profile.category());
                    assertFalse(profile.hasCustomQrRate());
                    assertEquals(new BigDecimal("0.0095"), profile.resolveEffectiveCommissionRate(PaymentMethod.KASPI_QR_GOLD));
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Применение индивидуальной ставки и инвалидация профиля в кэше")
    void testCustomRateAndEvict() {
        MerchantProfile custom = new MerchantProfile(
                888L,
                "VIP Partner",
                MerchantCategory.GROCERY,
                new BigDecimal("0.0050"),
                true
        );
        service.putProfile(custom);

        StepVerifier.create(service.getProfile(888L, MerchantCategory.OTHER))
                .assertNext(profile -> {
                    assertTrue(profile.hasCustomQrRate());
                    assertEquals(new BigDecimal("0.0050"), profile.resolveEffectiveCommissionRate(PaymentMethod.KASPI_QR_GOLD));
                })
                .verifyComplete();

        service.evictProfile(888L);

        StepVerifier.create(service.getProfile(888L, MerchantCategory.OTHER))
                .assertNext(profile -> assertFalse(profile.hasCustomQrRate()))
                .verifyComplete();
    }
}
