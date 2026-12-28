package com.aigateway.controlplane.config;

import com.aigateway.controlplane.tracing.TracingContext;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Subscription;
import org.slf4j.MDC;
import org.springframework.context.annotation.Configuration;
import reactor.core.CoreSubscriber;
import reactor.core.publisher.Hooks;
import reactor.core.publisher.Operators;
import reactor.util.context.Context;

/**
 * Reactor MDC Hook 설정
 *
 * 모든 Reactor 연산자에서 Reactor Context → MDC 자동 동기화
 * WebFlux 환경에서 스레드가 바뀌어도 MDC(transactionId)가 유지됨
 */
@Slf4j
@Configuration
public class ReactorMdcHookConfig {

    private static final String HOOK_KEY = "txid-mdc-hook";

    @PostConstruct
    public void enable() {
        Hooks.onEachOperator(HOOK_KEY,
                Operators.lift((scannable, subscriber) -> new MdcLifter<>(subscriber)));
        log.info("Reactor MDC Hook 활성화 완료");
    }

    @PreDestroy
    public void disable() {
        Hooks.resetOnEachOperator(HOOK_KEY);
    }

    static final class MdcLifter<T> implements CoreSubscriber<T> {
        private final CoreSubscriber<? super T> actual;

        MdcLifter(CoreSubscriber<? super T> actual) {
            this.actual = actual;
        }

        @Override
        public Context currentContext() {
            return actual.currentContext();
        }

        @Override
        public void onSubscribe(Subscription subscription) {
            copyContextToMdc(actual.currentContext());
            actual.onSubscribe(subscription);
        }

        @Override
        public void onNext(T t) {
            copyContextToMdc(actual.currentContext());
            actual.onNext(t);
        }

        @Override
        public void onError(Throwable t) {
            copyContextToMdc(actual.currentContext());
            actual.onError(t);
        }

        @Override
        public void onComplete() {
            copyContextToMdc(actual.currentContext());
            actual.onComplete();
        }

        /**
         * Reactor Context → MDC 동기화
         * Context에 값이 있을 때만 MDC 업데이트 (없으면 기존 값 유지)
         */
        private void copyContextToMdc(Context ctx) {
            String txid = ctx.getOrDefault(TracingContext.TRANSACTION_ID_KEY, null);
            if (txid != null) {
                MDC.put(TracingContext.TRANSACTION_ID_KEY, txid);
            }
            // Context에 없으면 MDC를 건드리지 않음 (기존 값 유지)
        }
    }
}
