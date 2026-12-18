package kz.kaspi.models.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Контракт входящего запроса на создание или обновление маркетингового правила.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RuleRequestDto(
        @NotBlank String campaignCode,
        @NotBlank String conditionExpression,
        @NotNull @DecimalMin("0.0000") @DecimalMax("0.6000") BigDecimal bonusRate,
        int priority,
        boolean active
) {
    /**
     * Проверяет, задана ли положительная ставка бонуса по правилу.
     */
    public boolean hasPositiveBonusRate() {
        return bonusRate != null && bonusRate.compareTo(BigDecimal.ZERO) > 0;
    }
}
