package kz.kaspi.ledger.analytics;

import org.springframework.data.elasticsearch.repository.ReactiveElasticsearchRepository;

public interface PricingAnalyticsRepository extends ReactiveElasticsearchRepository<PricingAnalyticsDocument, String> {
}
