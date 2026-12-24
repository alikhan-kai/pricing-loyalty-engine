package kz.kaspi.pricing.controller;

import kz.kaspi.models.dto.EvaluatePricingRequest;
import kz.kaspi.models.dto.EvaluatePricingResponse;
import kz.kaspi.models.dto.SplitDetail;
import kz.kaspi.models.enums.MerchantCategory;
import kz.kaspi.models.enums.PaymentMethod;
import kz.kaspi.models.enums.SplitStatus;
import kz.kaspi.pricing.exception.GlobalExceptionHandler;
import kz.kaspi.pricing.service.PricingEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@DisplayName("WebFlux-тестирование контроллера тарификации PricingController")
class PricingControllerTest {

    private PricingEvaluationService evaluationService;
    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        evaluationService = Mockito.mock(PricingEvaluationService.class);
        webTestClient = WebTestClient
                .bindToController(new PricingController(evaluationService))
                .controllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /v1/pricing/evaluate возвращает 200 OK и рассчитанный тариф")
    void testEvaluateEndpointReturnsOk() {
        UUID txId = UUID.randomUUID();
        EvaluatePricingRequest request = new EvaluatePricingRequest(
                txId,
                1001L,
                5001L,
                new BigDecimal("20000.00"),
                PaymentMethod.KASPI_QR_GOLD,
                MerchantCategory.GROCERY,
                "Almaty",
                0,
                Instant.now()
        );

        EvaluatePricingResponse mockResponse = new EvaluatePricingResponse(
                txId,
                new BigDecimal("20000.00"),
                new BigDecimal("0.0095"),
                new BigDecimal("190.00"),
                new BigDecimal("19810.00"),
                new BigDecimal("0.005"),
                new BigDecimal("100"),
                new BigDecimal("29900"),
                SplitStatus.FULL_AWARDED,
                SplitDetail.noSplit(new BigDecimal("20000.00"), new BigDecimal("100")),
                "KASPI_BASE_PROMO",
                Instant.now()
        );

        when(evaluationService.evaluate(any(EvaluatePricingRequest.class)))
                .thenReturn(Mono.just(mockResponse));

        webTestClient.post()
                .uri("/v1/pricing/evaluate")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.transactionId").isEqualTo(txId.toString())
                .jsonPath("$.merchantCommissionAmount").isEqualTo(190.00)
                .jsonPath("$.awardedBonuses").isEqualTo(100)
                .jsonPath("$.splitStatus").isEqualTo("FULL_AWARDED");
    }
}
