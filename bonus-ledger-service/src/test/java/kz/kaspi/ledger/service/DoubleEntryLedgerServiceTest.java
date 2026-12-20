package kz.kaspi.ledger.service;

import kz.kaspi.ledger.entity.LedgerEntry;
import kz.kaspi.ledger.metrics.LedgerMetricsRecorder;
import kz.kaspi.ledger.repository.BonusAccountRepository;
import kz.kaspi.ledger.repository.LedgerEntryRepository;
import kz.kaspi.ledger.repository.MerchantBalanceRepository;
import kz.kaspi.models.enums.MerchantCategory;
import kz.kaspi.models.enums.PaymentMethod;
import kz.kaspi.models.enums.SplitStatus;
import kz.kaspi.models.event.PricingLedgerEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("Тестирование сервиса двойной записи DoubleEntryLedgerService")
class DoubleEntryLedgerServiceTest {

    private LedgerEntryRepository ledgerEntryRepository;
    private MerchantBalanceRepository merchantBalanceRepository;
    private BonusAccountRepository bonusAccountRepository;
    private LedgerMetricsRecorder metricsRecorder;
    private DoubleEntryLedgerService service;

    @BeforeEach
    void setUp() {
        ledgerEntryRepository = Mockito.mock(LedgerEntryRepository.class);
        merchantBalanceRepository = Mockito.mock(MerchantBalanceRepository.class);
        bonusAccountRepository = Mockito.mock(BonusAccountRepository.class);
        metricsRecorder = Mockito.mock(LedgerMetricsRecorder.class);
        service = new DoubleEntryLedgerService(ledgerEntryRepository, merchantBalanceRepository, bonusAccountRepository, metricsRecorder);
    }

    @Test
    @DisplayName("Баланс двойной записи: сумма дебета равна сумме кредита (с бонусами)")
    void testDoubleEntryBalancedWithBonuses() {
        PricingLedgerEvent event = new PricingLedgerEvent(
                UUID.randomUUID(),
                1001L,
                2001L,
                new BigDecimal("10000.00"),
                new BigDecimal("95.00"),
                new BigDecimal("9905.00"),
                new BigDecimal("500"),
                PaymentMethod.KASPI_QR_GOLD,
                MerchantCategory.ELECTRONICS,
                "Almaty",
                SplitStatus.FULL_AWARDED,
                "KASPI_JUMA",
                Instant.now(),
                "trace-001"
        );

        List<LedgerEntry> entries = service.buildDoubleEntries(event);

        assertEquals(5, entries.size());

        BigDecimal totalDebit = entries.stream()
                .filter(e -> "DEBIT".equals(e.getEntryType()))
                .map(LedgerEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCredit = entries.stream()
                .filter(e -> "CREDIT".equals(e.getEntryType()))
                .map(LedgerEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(0, totalDebit.compareTo(totalCredit));
    }

    @Test
    @DisplayName("Идемпотентность: повторное событие с тем же transactionId игнорируется")
    void testDuplicateEventIgnored() {
        UUID txId = UUID.randomUUID();
        PricingLedgerEvent event = new PricingLedgerEvent(
                txId,
                1001L,
                2001L,
                new BigDecimal("5000.00"),
                new BigDecimal("47.50"),
                new BigDecimal("4952.50"),
                BigDecimal.ZERO,
                PaymentMethod.KASPI_QR_GOLD,
                MerchantCategory.GROCERY,
                "Astana",
                SplitStatus.NO_PROMO,
                null,
                Instant.now(),
                "trace-002"
        );

        when(ledgerEntryRepository.existsByTransactionId(txId)).thenReturn(Mono.just(true));

        StepVerifier.create(service.recordTransaction(event))
                .verifyComplete();

        verify(ledgerEntryRepository, never()).saveAll(any(Iterable.class));
        verify(merchantBalanceRepository, never()).save(any());
        verify(bonusAccountRepository, never()).save(any());
    }
}
