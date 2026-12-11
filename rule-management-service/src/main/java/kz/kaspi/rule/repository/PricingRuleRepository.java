package kz.kaspi.rule.repository;

import kz.kaspi.rule.entity.PricingRuleEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface PricingRuleRepository extends ReactiveCrudRepository<PricingRuleEntity, Long> {

    Flux<PricingRuleEntity> findAllByActiveTrueOrderByPriorityDesc();
}
