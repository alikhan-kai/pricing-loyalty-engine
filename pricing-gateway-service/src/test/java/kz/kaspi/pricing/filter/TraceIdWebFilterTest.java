package kz.kaspi.pricing.filter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Тестирование реактивного фильтра корреляции TraceIdWebFilter")
class TraceIdWebFilterTest {

    private final TraceIdWebFilter filter = new TraceIdWebFilter();

    @Test
    @DisplayName("Проброс входящего заголовка X-Trace-Id в ответ и Reactor Context")
    void testPropagatesIncomingTraceId() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/v1/pricing/evaluate")
                .header(TraceIdWebFilter.TRACE_ID_HEADER, "kaspi-trace-777")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicReference<String> capturedTraceId = new AtomicReference<>();

        WebFilterChain chain = ex -> Mono.deferContextual(ctx -> {
            capturedTraceId.set(ctx.get(TraceIdWebFilter.TRACE_ID_KEY));
            return Mono.empty();
        });

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertEquals("kaspi-trace-777", capturedTraceId.get());
        assertEquals("kaspi-trace-777", exchange.getResponse().getHeaders().getFirst(TraceIdWebFilter.TRACE_ID_HEADER));
    }

    @Test
    @DisplayName("Генерация нового X-Trace-Id при отсутствии входящего заголовка")
    void testGeneratesTraceIdWhenMissing() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/v1/pricing/evaluate").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        StepVerifier.create(filter.filter(exchange, ex -> Mono.empty()))
                .verifyComplete();

        String generated = exchange.getResponse().getHeaders().getFirst(TraceIdWebFilter.TRACE_ID_HEADER);
        assertNotNull(generated);
        assertFalse(generated.isBlank());
    }
}
