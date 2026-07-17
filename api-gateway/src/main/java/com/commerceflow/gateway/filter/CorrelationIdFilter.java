package com.commerceflow.gateway.filter;

import com.commerceflow.common.util.CorrelationIdGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Global filter that ensures every request has a correlation ID
 * for distributed tracing across microservices.
 */
@Slf4j
@Component
public class CorrelationIdFilter implements org.springframework.cloud.gateway.filter.GlobalFilter, Ordered {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String correlationId = exchange.getRequest().getHeaders().getFirst(CORRELATION_ID_HEADER);

        if (correlationId == null || correlationId.isBlank()) {
            correlationId = CorrelationIdGenerator.generate();
        }

        final String finalCorrelationId = correlationId;

        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .header(CORRELATION_ID_HEADER, finalCorrelationId)
                .build();

        log.info("[{}] {} {}", finalCorrelationId,
                exchange.getRequest().getMethod(),
                exchange.getRequest().getURI());

        return chain.filter(exchange.mutate().request(mutatedRequest).build())
                .doFinally(signalType ->
                        log.info("[{}] Response status: {}", finalCorrelationId,
                                exchange.getResponse().getStatusCode()));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
