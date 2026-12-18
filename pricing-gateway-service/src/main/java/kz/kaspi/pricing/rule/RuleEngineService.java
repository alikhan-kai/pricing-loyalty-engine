package kz.kaspi.pricing.rule;

import kz.kaspi.models.dto.EvaluatePricingRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Реактивный движок правил лояльности: сопоставляет контекст запроса с активными акциями.
 */
@Service
@RequiredArgsConstructor
public class RuleEngineService {

    private final MvelRuleCompiler compiler;
    private final List<DynamicRule> activeRules = new CopyOnWriteArrayList<>();

    public void updateRules(List<DynamicRule> newRules) {
        activeRules.clear();
        if (newRules != null) {
            newRules.stream()
                    .filter(DynamicRule::active)
                    .sorted(Comparator.comparingInt(DynamicRule::priority).reversed())
                    .forEach(activeRules::add);
        }
        compiler.clearCache();
    }

    /**
     * Точечно обновляет или добавляет правило в памяти без перезапуска инстанса.
     */
    public synchronized void upsertRule(DynamicRule rule) {
        if (rule == null || rule.ruleId() == null) {
            return;
        }
        activeRules.removeIf(existing -> rule.ruleId().equals(existing.ruleId()));
        if (rule.active()) {
            activeRules.add(rule);
            activeRules.sort(Comparator.comparingInt(DynamicRule::priority).reversed());
        }
        compiler.clearCache();
    }

    public RuleEvaluationResult evaluate(EvaluatePricingRequest request) {
        if (activeRules.isEmpty()) {
            return RuleEvaluationResult.noPromo();
        }

        Map<String, Object> context = Map.of(
                "amount", request.amount(),
                "paymentMethod", request.paymentMethod(),
                "category", request.category(),
                "city", request.city() != null ? request.city() : "",
                "installmentMonths", request.installmentMonths() != null ? request.installmentMonths() : 0
        );

        for (DynamicRule rule : activeRules) {
            if (compiler.evaluateCondition(rule.conditionExpression(), context)) {
                return new RuleEvaluationResult(rule.campaignCode(), rule.bonusRate(), rule.ruleId());
            }
        }

        return RuleEvaluationResult.noPromo();
    }
}
