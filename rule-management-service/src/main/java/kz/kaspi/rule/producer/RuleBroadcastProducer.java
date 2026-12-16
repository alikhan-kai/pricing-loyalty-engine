package kz.kaspi.rule.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import kz.kaspi.models.event.RuleUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderRecord;

/**
 * Продюсер широковещательных событий RuleUpdatedEvent в служебный топик Kafka
 * для горячей перекомпиляции правил в инстансах pricing-gateway-service.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RuleBroadcastProducer {

    private final ObjectMapper objectMapper;
    private final KafkaSender<String, String> ruleKafkaSender;

    @Value("${kaspi.rules.kafka.rule-broadcast-topic:rule-broadcast-events}")
    private String ruleBroadcastTopic;

    public Mono<Void> broadcastRuleUpdate(RuleUpdatedEvent event) {
        return Mono.fromCallable(() -> objectMapper.writeValueAsString(event))
                .flatMap(payload -> {
                    ProducerRecord<String, String> record = new ProducerRecord<>(
                            ruleBroadcastTopic,
                            String.valueOf(event.ruleId()),
                            payload
                    );
                    SenderRecord<String, String, Long> senderRecord = SenderRecord.create(record, event.ruleId());
                    return ruleKafkaSender.send(Mono.just(senderRecord))
                            .next()
                            .doOnSuccess(r -> log.info("Broadcasted rule update: ruleId={}, campaign={}", event.ruleId(), event.campaignCode()))
                            .doOnError(e -> log.error("Failed to broadcast rule update: ruleId={}", event.ruleId(), e))
                            .then();
                });
    }
}
