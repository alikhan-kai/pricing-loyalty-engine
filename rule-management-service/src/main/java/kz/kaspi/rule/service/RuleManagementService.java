package kz.kaspi.rule.service;

import kz.kaspi.models.event.RuleUpdatedEvent;
import kz.kaspi.rule.entity.PricingRuleEntity;
import kz.kaspi.rule.producer.RuleBroadcastProducer;
import kz.kaspi.rule.repository.PricingRuleRepository;
import kz.kaspi.rule.validation.RuleExpressionValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Реактивный сервис CRUD-управления маркетинговыми акциями и тарифными правилами.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RuleManagementService {

    private final PricingRuleRepository ruleRepository;
    private final RuleBroadcastProducer ruleBroadcastProducer;
    private final RuleExpressionValidator expressionValidator;

    public Flux<PricingRuleEntity> findAllActiveRules() {
        return ruleRepository.findAllByActiveTrueOrderByPriorityDesc();
    }

    public Mono<PricingRuleEntity> findById(Long id) {
        return ruleRepository.findById(id);
    }

    public Mono<PricingRuleEntity> createRule(PricingRuleEntity rule) {
        expressionValidator.validate(rule.getConditionExpression());
        Instant now = Instant.now();
        rule.setId(null);
        rule.setCreatedAt(now);
        rule.setUpdatedAt(now);
        return ruleRepository.save(rule)
                .flatMap(saved -> broadcast(saved).thenReturn(saved))
                .doOnSuccess(saved -> log.info("Created pricing rule id={}, campaign={}", saved.getId(), saved.getCampaignCode()));
    }

    public Mono<PricingRuleEntity> updateRule(Long id, PricingRuleEntity updated) {
        expressionValidator.validate(updated.getConditionExpression());
        return ruleRepository.findById(id)
                .flatMap(existing -> {
                    existing.setCampaignCode(updated.getCampaignCode());
                    existing.setConditionExpression(updated.getConditionExpression());
                    existing.setBonusRate(updated.getBonusRate());
                    existing.setPriority(updated.getPriority());
                    existing.setActive(updated.isActive());
                    existing.setUpdatedAt(Instant.now());
                    return ruleRepository.save(existing);
                })
                .flatMap(saved -> broadcast(saved).thenReturn(saved));
    }

    public Mono<Void> deactivateRule(Long id) {
        return ruleRepository.findById(id)
                .flatMap(existing -> {
                    existing.setActive(false);
                    existing.setUpdatedAt(Instant.now());
                    return ruleRepository.save(existing);
                })
                .flatMap(this::broadcast)
                .then();
    }

    private Mono<Void> broadcast(PricingRuleEntity entity) {
        RuleUpdatedEvent event = new RuleUpdatedEvent(
                entity.getId(),
                entity.getCampaignCode(),
                entity.getConditionExpression(),
                entity.getBonusRate(),
                entity.getPriority(),
                entity.isActive(),
                entity.getUpdatedAt()
        );
        return ruleBroadcastProducer.broadcastRuleUpdate(event);
    }
}
