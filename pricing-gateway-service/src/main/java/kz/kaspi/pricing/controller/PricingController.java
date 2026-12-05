package kz.kaspi.pricing.controller;

import jakarta.validation.Valid;
import kz.kaspi.models.dto.EvaluatePricingRequest;
import kz.kaspi.models.dto.EvaluatePricingResponse;
import kz.kaspi.pricing.service.PricingEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Реактивный HTTP-шлюз предрасчета эквайринг-комиссий и бонусов лояльности Kaspi.
 */
@RestController
@RequestMapping("/v1/pricing")
@RequiredArgsConstructor
public class PricingController {

    private final PricingEvaluationService pricingEvaluationService;

    @PostMapping(
            value = "/evaluate",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Mono<EvaluatePricingResponse> evaluatePricing(@Valid @RequestBody EvaluatePricingRequest request) {
        return pricingEvaluationService.evaluate(request);
    }
}
