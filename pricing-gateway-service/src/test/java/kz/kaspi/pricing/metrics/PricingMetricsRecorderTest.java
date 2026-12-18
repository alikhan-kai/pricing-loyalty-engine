package kz.kaspi.pricing.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import kz.kaspi.models.enums.PaymentMethod;
import kz.kaspi.models.enums.SplitStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("Тестирование регистратора бизнес-метрик PricingMetricsRecorder")
class PricingMetricsRecorderTest {

    private SimpleMeterRegistry meterRegistry;
    private PricingMetricsRecorder recorder;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        recorder = new PricingMetricsRecorder(meterRegistry);
    }

    @Test
    @DisplayName("Фиксация латентности расчета тарифа с тегом способа оплаты")
    void testRecordEvaluationLatency() {
        recorder.recordEvaluationLatency(Duration.ofMillis(7), PaymentMethod.KASPI_QR_GOLD);

        var timer = meterRegistry.find("kaspi.pricing.evaluation.latency")
                .tag("payment_method", "KASPI_QR_GOLD")
                .timer();

        assertNotNull(timer);
        assertEquals(1L, timer.count());
    }

    @Test
    @DisplayName("Инкремент счетчика статусов сплита бонусов")
    void testIncrementSplitCounter() {
        recorder.incrementSplitCounter(SplitStatus.SPLIT_TRANSACTION);
        recorder.incrementSplitCounter(SplitStatus.SPLIT_TRANSACTION);

        var counter = meterRegistry.find("kaspi.pricing.bonus.split.total")
                .tag("status", "SPLIT_TRANSACTION")
                .counter();

        assertNotNull(counter);
        assertEquals(2.0, counter.count());
    }
}
