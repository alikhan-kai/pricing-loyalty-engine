package kz.kaspi.rule.service;

import kz.kaspi.rule.entity.PricingRuleEntity;
import kz.kaspi.rule.producer.RuleBroadcastProducer;
import kz.kaspi.rule.repository.PricingRuleRepository;
import kz.kaspi.rule.validation.RuleExpressionValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Тестирование CRUD-сервиса управления правилами RuleManagementService")
class RuleManagementServiceTest {

    private PricingRuleRepository repository;
    private RuleBroadcastProducer broadcastProducer;
    private RuleManagementService service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(PricingRuleRepository.class);
        broadcastProducer = Mockito.mock(RuleBroadcastProducer.class);
        when(broadcastProducer.broadcastRuleUpdate(any())).thenReturn(Mono.empty());
        service = new RuleManagementService(repository, broadcastProducer, new RuleExpressionValidator());
    }

    @Test
    @DisplayName("Создание нового маркетингового правила проставляет временные метки")
    void testCreateRule() {
        PricingRuleEntity input = PricingRuleEntity.builder()
                .campaignCode("KASPI_JUMA")
                .conditionExpression("amount >= 100000")
                .bonusRate(new BigDecimal("0.10"))
                .priority(100)
                .active(true)
                .build();

        when(repository.save(any(PricingRuleEntity.class)))
                .thenAnswer(inv -> {
                    PricingRuleEntity entity = inv.getArgument(0);
                    entity.setId(42L);
                    return Mono.just(entity);
                });

        StepVerifier.create(service.createRule(input))
                .assertNext(saved -> {
                    assertEquals(42L, saved.getId());
                    assertNotNull(saved.getCreatedAt());
                    assertNotNull(saved.getUpdatedAt());
                    assertTrue(saved.isActive());
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Деактивация правила переводит флаг active в false")
    void testDeactivateRule() {
        PricingRuleEntity existing = PricingRuleEntity.builder()
                .id(10L)
                .campaignCode("OLD_PROMO")
                .active(true)
                .build();

        when(repository.findById(10L)).thenReturn(Mono.just(existing));
        when(repository.save(any(PricingRuleEntity.class)))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.deactivateRule(10L))
                .verifyComplete();

        assertFalse(existing.isActive());
    }
}
