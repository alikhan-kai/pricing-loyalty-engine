package kz.kaspi.ledger.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Неизменяемая строка бухгалтерского журнала двойной записи (Double-Entry).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("ledger_entries")
public class LedgerEntry {

    @Id
    private Long id;

    private UUID transactionId;
    private String entryType;
    private String accountType;
    private Long accountId;
    private BigDecimal amount;
    private String currency;
    private String campaignCode;
    private String traceId;
    private Instant createdAt;
}
