package kz.kaspi.pricing.service;

import com.github.benmanes.caffeine.cache.Cache;
import kz.kaspi.models.enums.MerchantCategory;
import kz.kaspi.pricing.model.MerchantProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Сервис быстрого доступа к профилям мерчантов через L1-кэш Caffeine.
 */
@Service
@RequiredArgsConstructor
public class MerchantProfileService {

    private final Cache<Long, MerchantProfile> merchantProfileCache;

    /**
     * Возвращает профиль мерчанта из локального кэша или формирует дефолтный профиль по категории.
     */
    public Mono<MerchantProfile> getProfile(Long merchantId, MerchantCategory fallbackCategory) {
        return Mono.fromSupplier(() -> {
            MerchantProfile cached = merchantProfileCache.getIfPresent(merchantId);
            if (cached != null) {
                return cached;
            }
            MerchantProfile defaultProfile = MerchantProfile.ofDefault(
                    merchantId,
                    "Merchant-" + merchantId,
                    fallbackCategory
            );
            merchantProfileCache.put(merchantId, defaultProfile);
            return defaultProfile;
        });
    }

    /**
     * Принудительно обновляет профиль мерчанта в локальном кэше.
     */
    public void putProfile(MerchantProfile profile) {
        if (profile != null && profile.merchantId() != null) {
            merchantProfileCache.put(profile.merchantId(), profile);
        }
    }

    /**
     * Инвалидирует запись мерчанта в кэше при изменении тарифного плана.
     */
    public void evictProfile(Long merchantId) {
        if (merchantId != null) {
            merchantProfileCache.invalidate(merchantId);
        }
    }
}
