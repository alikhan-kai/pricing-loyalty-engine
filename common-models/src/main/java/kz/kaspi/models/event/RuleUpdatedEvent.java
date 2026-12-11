package kz.kaspi.models.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Служебное событие широковещательной рассылки (rule-broadcast-events) об обновлении
 * маркетингового правила для горячей перекомпиляции байткода в инстансах pricing-gateway-service.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RuleUpdatedEvent(
        Long ruleId,
        String campaignCode,
        String conditionExpression,
        BigDecimal bonusRate,
        int priority,
        boolean active,
        Instant updatedAt
) {
}
