package kz.kaspi.ledger.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Регистратор метрик Micrometer для мониторинга пропускной способности леджера,
 * идемпотентных дубликатов и сообщений, направленных в DLQ.
 */
@Component
@RequiredArgsConstructor
public class LedgerMetricsRecorder {

    private final MeterRegistry meterRegistry;

    public void incrementRecordedTransactions() {
        Counter.builder("kaspi.ledger.transactions.recorded.total")
                .description("Total double-entry transactions committed to PostgreSQL")
                .register(meterRegistry)
                .increment();
    }

    public void incrementDuplicateEvents() {
        Counter.builder("kaspi.ledger.transactions.duplicate.total")
                .description("Total duplicate events skipped by idempotency check")
                .register(meterRegistry)
                .increment();
    }

    public void incrementDlqEvents() {
        Counter.builder("kaspi.ledger.transactions.dlq.total")
                .description("Total malformed or failed events routed to DLQ")
                .register(meterRegistry)
                .increment();
    }
}
