package kz.kaspi.pricing.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import kz.kaspi.models.event.RuleUpdatedEvent;
import kz.kaspi.pricing.rule.DynamicRule;
import kz.kaspi.pricing.rule.RuleEngineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.Disposable;
import reactor.core.publisher.Mono;
import reactor.kafka.receiver.KafkaReceiver;

/**
 * Слушатель служебного топика rule-broadcast-events для горячего обновления
 * скомпилированных правил лояльности в памяти шлюза.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RuleBroadcastListener {

    private final KafkaReceiver<String, String> ruleBroadcastKafkaReceiver;
    private final ObjectMapper objectMapper;
    private final RuleEngineService ruleEngineService;

    private Disposable subscription;

    @PostConstruct
    public void startListening() {
        subscription = ruleBroadcastKafkaReceiver.receive()
                .flatMap(record -> Mono.fromCallable(() -> objectMapper.readValue(record.value(), RuleUpdatedEvent.class))
                        .doOnNext(this::applyRuleUpdate)
                        .doOnSuccess(ignored -> record.receiverOffset().acknowledge())
                        .onErrorResume(err -> {
                            log.error("Failed to parse RuleUpdatedEvent at offset={}", record.offset(), err);
                            record.receiverOffset().acknowledge();
                            return Mono.empty();
                        }))
                .subscribe(
                        null,
                        error -> log.error("Fatal error in RuleBroadcastListener stream", error)
                );
    }

    private void applyRuleUpdate(RuleUpdatedEvent event) {
        DynamicRule dynamicRule = new DynamicRule(
                event.ruleId(),
                event.campaignCode(),
                event.conditionExpression(),
                event.bonusRate(),
                event.priority(),
                event.active()
        );
        ruleEngineService.upsertRule(dynamicRule);
        log.info("Hot-reloaded rule id={}, campaign={}, active={}", event.ruleId(), event.campaignCode(), event.active());
    }

    @PreDestroy
    public void stopListening() {
        if (subscription != null && !subscription.isDisposed()) {
            subscription.dispose();
        }
    }
}
