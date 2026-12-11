package kz.kaspi.rule.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * R2DBC-сущность динамического маркетингового правила в PostgreSQL.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("pricing_rules")
public class PricingRuleEntity {

    @Id
    private Long id;

    private String campaignCode;
    private String conditionExpression;
    private BigDecimal bonusRate;
    private int priority;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}
