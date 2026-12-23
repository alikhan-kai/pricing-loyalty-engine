package kz.kaspi.pricing.controller;

import kz.kaspi.pricing.model.MerchantProfile;
import kz.kaspi.pricing.service.MerchantProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

/**
 * Административный REST-контроллер управления локальным L1-кэшем профилей мерчантов.
 */
@RestController
@RequestMapping("/v1/admin/merchants")
@RequiredArgsConstructor
public class MerchantProfileAdminController {

    private final MerchantProfileService merchantProfileService;

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> upsertMerchantProfile(@RequestBody MerchantProfile profile) {
        return Mono.fromRunnable(() -> merchantProfileService.putProfile(profile));
    }

    @DeleteMapping("/{merchantId}/cache")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> evictMerchantCache(@PathVariable Long merchantId) {
        return Mono.fromRunnable(() -> merchantProfileService.evictProfile(merchantId));
    }
}
