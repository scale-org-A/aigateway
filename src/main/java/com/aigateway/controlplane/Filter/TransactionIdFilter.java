package com.aigateway.controlplane.Filter;

import com.aigateway.controlplane.tracing.TracingContext;
import io.micrometer.tracing.BaggageInScope;
import io.micrometer.tracing.Tracer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Transaction ID 필터
 *
 * Gateway에서 전달한 X-Transaction-Id 헤더값을 읽어서
 * 1) Reactor Context에 저장 (SSOT - Single Source of Truth)
 * 2) Micrometer Tracing Baggage에 저장 (분산 추적/Tempo 연동용)
 *
 * MDC 동기화는 TracingContext 유틸리티 또는
 * Hooks.enableAutomaticContextPropagation()에 의해 처리된다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionIdFilter implements WebFilter {

    public static final String TXID_HEADER = "X-Transaction-Id";

    private final Tracer tracer;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String txid = exchange.getRequest().getHeaders().getFirst(TXID_HEADER);

        if (txid == null || txid.isBlank()) {
            return chain.filter(exchange);
        }

        // deferContextual을 사용해서 Context 설정 후 MDC 직접 동기화
        return Mono.deferContextual(ctx -> {
            // Context에서 읽어서 MDC에 직접 설정 (MdcLifter보다 먼저 실행됨)
            MDC.put(TracingContext.TRANSACTION_ID_KEY, txid);
            log.debug("TXID-FILTER [OPEN] txid={}", txid);

            BaggageInScope scope = tracer.createBaggageInScope(TracingContext.TRANSACTION_ID_KEY, txid);

            return chain.filter(exchange)
                    .doFinally(signal -> TracingContext.runWithMdc(ctx, () -> {
                        log.debug("TXID-FILTER [CLOSE:{}] txid={}", signal, txid);
                        try {
                            scope.close();
                        } catch (Exception e) {
                            log.warn("Failed to close baggage scope: {}", e.getMessage());
                        }
                    }));
        }).contextWrite(TracingContext.putTransactionId(txid));
    }

}