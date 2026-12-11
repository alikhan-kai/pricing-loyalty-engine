package kz.kaspi.rule.controller;

import kz.kaspi.rule.entity.PricingRuleEntity;
import kz.kaspi.rule.service.RuleManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Административный REST API контура управления акциями и динамическими правилами.
 */
@RestController
@RequestMapping("/v1/rules")
@RequiredArgsConstructor
public class RuleManagementController {

    private final RuleManagementService ruleManagementService;

    @GetMapping("/active")
    public Flux<PricingRuleEntity> listActiveRules() {
        return ruleManagementService.findAllActiveRules();
    }

    @GetMapping("/{id}")
    public Mono<PricingRuleEntity> getRule(@PathVariable Long id) {
        return ruleManagementService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<PricingRuleEntity> createRule(@RequestBody PricingRuleEntity rule) {
        return ruleManagementService.createRule(rule);
    }

    @PutMapping("/{id}")
    public Mono<PricingRuleEntity> updateRule(@PathVariable Long id, @RequestBody PricingRuleEntity rule) {
        return ruleManagementService.updateRule(id, rule);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deactivateRule(@PathVariable Long id) {
        return ruleManagementService.deactivateRule(id);
    }
}
