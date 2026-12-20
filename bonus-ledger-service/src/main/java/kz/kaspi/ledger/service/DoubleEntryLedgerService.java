package kz.kaspi.ledger.service;

import kz.kaspi.ledger.entity.BonusAccount;
import kz.kaspi.ledger.entity.LedgerEntry;
import kz.kaspi.ledger.entity.MerchantBalance;
import kz.kaspi.ledger.metrics.LedgerMetricsRecorder;
import kz.kaspi.ledger.repository.BonusAccountRepository;
import kz.kaspi.ledger.repository.LedgerEntryRepository;
import kz.kaspi.ledger.repository.MerchantBalanceRepository;
import kz.kaspi.models.constant.KaspiPricingConstants;
import kz.kaspi.models.event.PricingLedgerEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Реактивный сервис финансового учета по схеме двойной записи (Double-Entry Accounting).
 * Обеспечивает идемпотентность по transactionId и обновление балансов без блокировки потоков.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DoubleEntryLedgerService {

    private static final long BANK_ACQUIRING_ACCOUNT_ID = 1L;
    private static final long MARKETING_BUDGET_ACCOUNT_ID = 2L;

    private final LedgerEntryRepository ledgerEntryRepository;
    private final MerchantBalanceRepository merchantBalanceRepository;
    private final BonusAccountRepository bonusAccountRepository;
    private final LedgerMetricsRecorder metricsRecorder;

    @Transactional
    public Mono<Void> recordTransaction(PricingLedgerEvent event) {
        return ledgerEntryRepository.existsByTransactionId(event.transactionId())
                .flatMap(exists -> {
                    if (Boolean.TRUE.equals(exists)) {
                        log.debug("Duplicate ledger event ignored: txId={}", event.transactionId());
                        metricsRecorder.incrementDuplicateEvents();
                        return Mono.empty();
                    }

                    List<LedgerEntry> entries = buildDoubleEntries(event);
                    Mono<Void> saveEntries = ledgerEntryRepository.saveAll(Flux.fromIterable(entries)).then();
                    Mono<Void> updateMerchant = updateMerchantBalance(event);
                    Mono<Void> updateBonus = event.hasBonuses() ? updateBonusAccount(event) : Mono.empty();

                    return saveEntries
                            .then(Mono.when(updateMerchant, updateBonus))
                            .doOnSuccess(ignored -> metricsRecorder.incrementRecordedTransactions());
                });
    }

    List<LedgerEntry> buildDoubleEntries(PricingLedgerEvent event) {
        Instant now = Instant.now();
        List<LedgerEntry> entries = new ArrayList<>();

        // 1. Дебет счета оплаты клиента на полную сумму покупки
        entries.add(LedgerEntry.builder()
                .transactionId(event.transactionId())
                .entryType("DEBIT")
                .accountType("CLIENT_PAYMENT")
                .accountId(event.userId())
                .amount(event.amount())
                .currency(KaspiPricingConstants.DEFAULT_CURRENCY)
                .campaignCode(event.appliedCampaignCode())
                .traceId(event.traceId())
                .createdAt(now)
                .build());

        // 2. Кредит счета мерчанта на сумму чистой выплаты (Net Settlement)
        entries.add(LedgerEntry.builder()
                .transactionId(event.transactionId())
                .entryType("CREDIT")
                .accountType("MERCHANT_PAYOUT")
                .accountId(event.merchantId())
                .amount(event.merchantPayoutAmount())
                .currency(KaspiPricingConstants.DEFAULT_CURRENCY)
                .campaignCode(event.appliedCampaignCode())
                .traceId(event.traceId())
                .createdAt(now)
                .build());

        // 3. Кредит счета доходов банка на сумму эквайринг-комиссии
        if (event.merchantCommissionAmount() != null && event.merchantCommissionAmount().compareTo(BigDecimal.ZERO) > 0) {
            entries.add(LedgerEntry.builder()
                    .transactionId(event.transactionId())
                    .entryType("CREDIT")
                    .accountType("BANK_COMMISSION")
                    .accountId(BANK_ACQUIRING_ACCOUNT_ID)
                    .amount(event.merchantCommissionAmount())
                    .currency(KaspiPricingConstants.DEFAULT_CURRENCY)
                    .campaignCode(event.appliedCampaignCode())
                    .traceId(event.traceId())
                    .createdAt(now)
                    .build());
        }

        // 4. Двойная запись начисления бонусов из маркетингового бюджета
        if (event.hasBonuses()) {
            entries.add(LedgerEntry.builder()
                    .transactionId(event.transactionId())
                    .entryType("DEBIT")
                    .accountType("MARKETING_BUDGET")
                    .accountId(MARKETING_BUDGET_ACCOUNT_ID)
                    .amount(event.awardedBonuses())
                    .currency(KaspiPricingConstants.DEFAULT_CURRENCY)
                    .campaignCode(event.appliedCampaignCode())
                    .traceId(event.traceId())
                    .createdAt(now)
                    .build());

            entries.add(LedgerEntry.builder()
                    .transactionId(event.transactionId())
                    .entryType("CREDIT")
                    .accountType("CLIENT_BONUS")
                    .accountId(event.userId())
                    .amount(event.awardedBonuses())
                    .currency(KaspiPricingConstants.DEFAULT_CURRENCY)
                    .campaignCode(event.appliedCampaignCode())
                    .traceId(event.traceId())
                    .createdAt(now)
                    .build());
        }

        return entries;
    }

    private Mono<Void> updateMerchantBalance(PricingLedgerEvent event) {
        return merchantBalanceRepository.findById(event.merchantId())
                .map(existing -> {
                    existing.setTotalVolume(existing.getTotalVolume().add(event.amount()));
                    existing.setTotalCommission(existing.getTotalCommission().add(event.merchantCommissionAmount()));
                    existing.setNetPayoutBalance(existing.getNetPayoutBalance().add(event.merchantPayoutAmount()));
                    existing.setUpdatedAt(Instant.now());
                    existing.setNewRecord(false);
                    return existing;
                })
                .switchIfEmpty(Mono.fromSupplier(() -> MerchantBalance.builder()
                        .merchantId(event.merchantId())
                        .totalVolume(event.amount())
                        .totalCommission(event.merchantCommissionAmount())
                        .netPayoutBalance(event.merchantPayoutAmount())
                        .updatedAt(Instant.now())
                        .isNewRecord(true)
                        .build()))
                .flatMap(merchantBalanceRepository::save)
                .then();
    }

    private Mono<Void> updateBonusAccount(PricingLedgerEvent event) {
        return bonusAccountRepository.findById(event.userId())
                .map(existing -> {
                    existing.setBalance(existing.getBalance().add(event.awardedBonuses()));
                    existing.setUpdatedAt(Instant.now());
                    existing.setNewRecord(false);
                    return existing;
                })
                .switchIfEmpty(Mono.fromSupplier(() -> BonusAccount.builder()
                        .userId(event.userId())
                        .balance(event.awardedBonuses())
                        .updatedAt(Instant.now())
                        .isNewRecord(true)
                        .build()))
                .flatMap(bonusAccountRepository::save)
                .then();
    }
}
