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
 * Агрегированный финансовый баланс мерчанта Kaspi Pay.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("merchant_balances")
public class MerchantBalance implements Persistable<Long> {

    @Id
    private Long merchantId;

    private BigDecimal totalVolume;
    private BigDecimal totalCommission;
    private BigDecimal netPayoutBalance;
    private Instant updatedAt;

    @Transient
    @Builder.Default
    private boolean isNewRecord = false;

    @Override
    public Long getId() {
        return merchantId;
    }

    @Override
    public boolean isNew() {
        return isNewRecord;
    }
}
