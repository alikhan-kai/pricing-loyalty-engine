package kz.kaspi.ledger.analytics;

import org.springframework.data.elasticsearch.repository.ReactiveElasticsearchRepository;
import reactor.core.publisher.Flux;

public interface PricingAnalyticsRepository extends ReactiveElasticsearchRepository<PricingAnalyticsDocument, String> {

    Flux<PricingAnalyticsDocument> findByCampaignCode(String campaignCode);

    Flux<PricingAnalyticsDocument> findByCity(String city);
}
