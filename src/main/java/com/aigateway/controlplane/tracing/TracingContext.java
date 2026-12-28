package com.aigateway.controlplane.tracing;

import org.slf4j.MDC;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;
import reactor.util.context.ContextView;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Reactor Context <-> MDC 브릿지 유틸리티
 *
 * 설계 원칙:
 * - Reactor Context가 Single Source of Truth (SSOT)
 * - MDC는 로깅 직전에만 동기화
 * - 스레드 오염 방지를 위해 사용 후 즉시 정리
 */
public final class TracingContext {

    public static final String TRANSACTION_ID_KEY = "transactionId";

    private TracingContext() {
    }

    // ========== Context 읽기 ==========

    /**
     * Context에서 transactionId 조회
     */
    public static Optional<String> getTransactionId(ContextView ctx) {
        return ctx.getOrEmpty(TRANSACTION_ID_KEY);
    }

    /**
     * Context에서 transactionId 조회 (기본값 반환)
     */
    public static String getTransactionIdOrDefault(ContextView ctx, String defaultValue) {
        return ctx.getOrDefault(TRANSACTION_ID_KEY, defaultValue);
    }

    // ========== MDC 동기화 실행 ==========

    /**
     * Context 기반 MDC 동기화 후 Runnable 실행
     * - 실행 전: Context -> MDC 복사
     * - 실행 후: MDC 정리 (스레드 오염 방지)
     */
    public static void runWithMdc(ContextView ctx, Runnable action) {
        String txid = ctx.getOrDefault(TRANSACTION_ID_KEY, null);
        String prev = MDC.get(TRANSACTION_ID_KEY);

        if (txid != null) {
            MDC.put(TRANSACTION_ID_KEY, txid);
        }

        try {
            action.run();
        } finally {
            restoreMdc(TRANSACTION_ID_KEY, prev);
        }
    }

    /**
     * Context 기반 MDC 동기화 후 Supplier 실행
     */
    public static <T> T callWithMdc(ContextView ctx, Supplier<T> supplier) {
        String txid = ctx.getOrDefault(TRANSACTION_ID_KEY, null);
        String prev = MDC.get(TRANSACTION_ID_KEY);

        if (txid != null) {
            MDC.put(TRANSACTION_ID_KEY, txid);
        }

        try {
            return supplier.get();
        } finally {
            restoreMdc(TRANSACTION_ID_KEY, prev);
        }
    }

    // ========== Reactive 연산자 래퍼 ==========

    /**
     * Mono.deferContextual 래퍼 - MDC 자동 동기화
     * 람다 진입 시점에 MDC 동기화 (MdcLifter보다 먼저 실행됨)
     */
    public static <T> Mono<T> deferWithMdc(Function<ContextView, Mono<T>> monoSupplier) {
        return Mono.deferContextual(ctx -> {
            String txid = ctx.getOrDefault(TRANSACTION_ID_KEY, null);
            String prev = MDC.get(TRANSACTION_ID_KEY);  // 이전 값 저장

            if (txid != null) {
                MDC.put(TRANSACTION_ID_KEY, txid);
            }

            return monoSupplier.apply(ctx)
                    .doFinally(signal -> restoreMdc(TRANSACTION_ID_KEY, prev));  // 정리!
        });
    }

    /**
     * Flux.deferContextual 래퍼 - MDC 자동 동기화
     */
    public static <T> Flux<T> deferFluxWithMdc(Function<ContextView, Flux<T>> fluxSupplier) {
        return Flux.deferContextual(ctx -> {
            String txid = ctx.getOrDefault(TRANSACTION_ID_KEY, null);
            String prev = MDC.get(TRANSACTION_ID_KEY);

            if (txid != null) {
                MDC.put(TRANSACTION_ID_KEY, txid);
            }

            return fluxSupplier.apply(ctx)
                    .doFinally(signal -> restoreMdc(TRANSACTION_ID_KEY, prev));
        });
    }

    /**
     * doOnNext/doOnError 등에서 사용할 Consumer 래퍼
     */
    public static <T> Consumer<T> wrapConsumer(ContextView ctx, Consumer<T> consumer) {
        return item -> runWithMdc(ctx, () -> consumer.accept(item));
    }

    // ========== Context 저장 ==========

    /**
     * transactionId를 Context에 저장하는 contextWrite용 Function
     */
    public static Function<Context, Context> putTransactionId(String transactionId) {
        return ctx -> ctx.put(TRANSACTION_ID_KEY, transactionId);
    }

    // ========== 내부 헬퍼 ==========

    private static void restoreMdc(String key, String previousValue) {
        if (previousValue == null) {
            MDC.remove(key);
        } else {
            MDC.put(key, previousValue);
        }
    }
}
