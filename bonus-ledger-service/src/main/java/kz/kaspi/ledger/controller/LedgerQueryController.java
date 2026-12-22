package kz.kaspi.ledger.controller;

import kz.kaspi.ledger.analytics.CampaignBurnRateSummary;
import kz.kaspi.ledger.analytics.LoyaltyAnalyticsService;
import kz.kaspi.ledger.entity.BonusAccount;
import kz.kaspi.ledger.entity.LedgerEntry;
import kz.kaspi.ledger.entity.MerchantBalance;
import kz.kaspi.ledger.repository.BonusAccountRepository;
import kz.kaspi.ledger.repository.LedgerEntryRepository;
import kz.kaspi.ledger.repository.MerchantBalanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Реактивный read-only REST API для просмотра балансов мерчантов, бонусных счетов
 * и бухгалтерских проводок по транзакции.
 */
@RestController
@RequestMapping("/v1/ledger")
@RequiredArgsConstructor
public class LedgerQueryController {

    private final MerchantBalanceRepository merchantBalanceRepository;
    private final BonusAccountRepository bonusAccountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final LoyaltyAnalyticsService loyaltyAnalyticsService;

    @GetMapping("/merchants/{merchantId}/balance")
    public Mono<MerchantBalance> getMerchantBalance(@PathVariable Long merchantId) {
        return merchantBalanceRepository.findById(merchantId);
    }

    @GetMapping("/users/{userId}/bonuses")
    public Mono<BonusAccount> getUserBonusAccount(@PathVariable Long userId) {
        return bonusAccountRepository.findById(userId);
    }

    @GetMapping("/transactions/{transactionId}/entries")
    public Flux<LedgerEntry> getTransactionEntries(@PathVariable UUID transactionId) {
        return ledgerEntryRepository.findByTransactionId(transactionId);
    }

    @GetMapping("/analytics/campaigns/{campaignCode}/burn-rate")
    public Mono<CampaignBurnRateSummary> getCampaignBurnRate(@PathVariable String campaignCode) {
        return loyaltyAnalyticsService.calculateCampaignBurnRate(campaignCode);
    }
}
