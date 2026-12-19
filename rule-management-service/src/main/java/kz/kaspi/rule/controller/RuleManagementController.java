package kz.kaspi.rule.controller;

import jakarta.validation.Valid;
import kz.kaspi.models.dto.RuleRequestDto;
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
    public Mono<PricingRuleEntity> createRule(@Valid @RequestBody RuleRequestDto request) {
        return ruleManagementService.createRule(toEntity(request));
    }

    @PutMapping("/{id}")
    public Mono<PricingRuleEntity> updateRule(@PathVariable Long id, @Valid @RequestBody RuleRequestDto request) {
        return ruleManagementService.updateRule(id, toEntity(request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deactivateRule(@PathVariable Long id) {
        return ruleManagementService.deactivateRule(id);
    }

    private PricingRuleEntity toEntity(RuleRequestDto request) {
        return PricingRuleEntity.builder()
                .campaignCode(request.campaignCode())
                .conditionExpression(request.conditionExpression())
                .bonusRate(request.bonusRate())
                .priority(request.priority())
                .active(request.active())
                .build();
    }
}
