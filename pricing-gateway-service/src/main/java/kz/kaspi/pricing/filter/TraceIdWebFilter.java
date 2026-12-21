package kz.kaspi.pricing.filter;

import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

import java.util.UUID;

/**
 * Реактивный WebFilter для сквозного проброса корреляционного X-Trace-Id
 * через Reactor Context между потоками Netty EventLoop.
 */
@Component
public class TraceIdWebFilter implements WebFilter {

    public static final String TRACE_ID_HEADER = "X-Trace-Id";
    public static final String TRACE_ID_KEY = "kaspi.traceId";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String incomingTraceId = exchange.getRequest().getHeaders().getFirst(TRACE_ID_HEADER);
        String traceId = (incomingTraceId != null && !incomingTraceId.isBlank())
                ? incomingTraceId.trim()
                : UUID.randomUUID().toString();

        exchange.getResponse().getHeaders().set(TRACE_ID_HEADER, traceId);

        return chain.filter(exchange)
                .contextWrite(Context.of(TRACE_ID_KEY, traceId));
    }
}
