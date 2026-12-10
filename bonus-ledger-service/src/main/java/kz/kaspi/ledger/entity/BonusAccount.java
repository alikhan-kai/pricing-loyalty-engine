package kz.kaspi.ledger.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Бонусный счет клиента в экосистеме Kaspi (несгораемые бонусы, 1 бонус = 1 KZT).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("bonus_accounts")
public class BonusAccount implements Persistable<Long> {

    @Id
    private Long userId;

    private BigDecimal balance;
    private Instant updatedAt;

    @Transient
    @Builder.Default
    private boolean isNewRecord = false;

    @Override
    public Long getId() {
        return userId;
    }

    @Override
    public boolean isNew() {
        return isNewRecord;
    }
}
