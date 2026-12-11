package kz.kaspi.ledger.analytics;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Документ Elasticsearch для операционной аналитики лояльности,
 * расчета Burn Rate маркетинговых бюджетов и срезов Kibana.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "kaspi-pricing-analytics")
public class PricingAnalyticsDocument {

    @Id
    private String transactionId;

    @Field(type = FieldType.Long)
    private Long userId;

    @Field(type = FieldType.Long)
    private Long merchantId;

    @Field(type = FieldType.Double)
    private BigDecimal amount;

    @Field(type = FieldType.Double)
    private BigDecimal commissionAmount;

    @Field(type = FieldType.Double)
    private BigDecimal awardedBonuses;

    @Field(type = FieldType.Keyword)
    private String paymentMethod;

    @Field(type = FieldType.Keyword)
    private String category;

    @Field(type = FieldType.Keyword)
    private String city;

    @Field(type = FieldType.Keyword)
    private String splitStatus;

    @Field(type = FieldType.Keyword)
    private String campaignCode;

    @Field(type = FieldType.Date)
    private Instant occurredAt;

    @Field(type = FieldType.Keyword)
    private String traceId;
}
