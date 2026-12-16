package kz.kaspi.pricing.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import kz.kaspi.models.enums.PaymentMethod;
import kz.kaspi.models.enums.SplitStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Регистратор кастомных бизнес-метрик Micrometer/Prometheus для мониторинга SLA (< 15ms)
 * и статистики срабатывания лимитов бонусов.
 */
@Component
@RequiredArgsConstructor
public class PricingMetricsRecorder {

    private final MeterRegistry meterRegistry;

    public void recordEvaluationLatency(Duration duration, PaymentMethod paymentMethod) {
        Timer.builder("kaspi.pricing.evaluation.latency")
                .description("Latency of real-time pricing and bonus evaluation")
                .tag("payment_method", paymentMethod != null ? paymentMethod.name() : "UNKNOWN")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry)
                .record(duration);
    }

    public void incrementSplitCounter(SplitStatus splitStatus) {
        Counter.builder("kaspi.pricing.bonus.split.total")
                .description("Total transactions grouped by bonus split status")
                .tag("status", splitStatus != null ? splitStatus.name() : "UNKNOWN")
                .register(meterRegistry)
                .increment();
    }
}
