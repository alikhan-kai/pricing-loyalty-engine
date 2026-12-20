package kz.kaspi.ledger.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("Тестирование метрик финансового леджера LedgerMetricsRecorder")
class LedgerMetricsRecorderTest {

    private SimpleMeterRegistry meterRegistry;
    private LedgerMetricsRecorder recorder;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        recorder = new LedgerMetricsRecorder(meterRegistry);
    }

    @Test
    @DisplayName("Инкремент счетчиков проводок, дубликатов и DLQ")
    void testCountersIncrement() {
        recorder.incrementRecordedTransactions();
        recorder.incrementRecordedTransactions();
        recorder.incrementDuplicateEvents();
        recorder.incrementDlqEvents();

        var recorded = meterRegistry.find("kaspi.ledger.transactions.recorded.total").counter();
        var duplicate = meterRegistry.find("kaspi.ledger.transactions.duplicate.total").counter();
        var dlq = meterRegistry.find("kaspi.ledger.transactions.dlq.total").counter();

        assertNotNull(recorded);
        assertNotNull(duplicate);
        assertNotNull(dlq);
        assertEquals(2.0, recorded.count());
        assertEquals(1.0, duplicate.count());
        assertEquals(1.0, dlq.count());
    }
}
