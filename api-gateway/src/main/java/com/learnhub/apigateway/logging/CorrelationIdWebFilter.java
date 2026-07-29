package com.learnhub.apigateway.logging;

import lombok.extern.slf4j.Slf4j;
import net.logstash.logback.argument.StructuredArguments;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdWebFilter implements WebFilter {

    public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String correlationId = resolveCorrelationId(exchange);

        ServerHttpRequest request = exchange.getRequest().mutate()
                .header(CORRELATION_ID_HEADER, correlationId)
                .build();
        ServerWebExchange mutatedExchange = exchange.mutate().request(request).build();

        mutatedExchange.getResponse().beforeCommit(() -> {
            mutatedExchange.getResponse().getHeaders().set(CORRELATION_ID_HEADER, correlationId);
            return Mono.empty();
        });

        String method = request.getMethod() != null ? request.getMethod().name() : "UNKNOWN";
        String path = request.getURI().getPath();
        long start = System.currentTimeMillis();

        log.info("Incoming request", StructuredArguments.keyValue("correlationId", correlationId),
                StructuredArguments.keyValue("method", method), StructuredArguments.keyValue("path", path));

        return chain.filter(mutatedExchange)
                .doFinally(signalType -> {
                    long durationMs = System.currentTimeMillis() - start;
                    log.info("Completed request",
                            StructuredArguments.keyValue("correlationId", correlationId),
                            StructuredArguments.keyValue("method", method),
                            StructuredArguments.keyValue("path", path),
                            StructuredArguments.keyValue("status", mutatedExchange.getResponse().getStatusCode()),
                            StructuredArguments.keyValue("durationMs", durationMs));
                });
    }

    private String resolveCorrelationId(ServerWebExchange exchange) {
        String incoming = exchange.getRequest().getHeaders().getFirst(CORRELATION_ID_HEADER);
        return StringUtils.hasText(incoming) ? incoming : UUID.randomUUID().toString();
    }
}
