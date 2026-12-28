package com.aigateway.controlplane.policy;

import com.aigateway.controlplane.exception.AiServiceErrorCode;
import com.aigateway.controlplane.exception.BizException;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import reactor.util.retry.Retry;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class RetryPolicy {

    private static final int STREAM_MAX_RETRIES = 5;
    private static final Duration STREAM_BACKOFF = Duration.ofMillis(1000);
    private static final double STREAM_JITTER = 0.3;

    private static final int EMBEDDING_MAX_RETRIES = 2;
    private static final Duration EMBEDDING_BACKOFF = Duration.ofMillis(1000);
    private static final double EMBEDDING_JITTER = 0.3;

    public boolean isRetryable(Throwable e) {
        // 1) BizException으로 매핑된 경우
        if (e instanceof BizException be) {
            var code = be.getErrorCode();

            // Retryable: 외부 AI 서비스 에러 중 재시도 가능한 것들
            return code == AiServiceErrorCode.ERROR   // 502
                    || code == AiServiceErrorCode.UNAVAILABLE      // 503
                    || code == AiServiceErrorCode.TIMEOUT; // 504
        }

        // 2) WebClientResponseException (혹시 변환 안된 경우)
        if (e instanceof WebClientResponseException wex) {
            int s = wex.getStatusCode().value();
            return s >= 500 && s <= 599;
        }

        // 3) 네트워크/타임아웃 에러
        return e instanceof TimeoutException || e instanceof IOException;
    }

    public Retry streamRetry(AtomicBoolean streamStarted) {
        return Retry.backoff(STREAM_MAX_RETRIES, STREAM_BACKOFF)
                .jitter(STREAM_JITTER)
                .filter(e -> !streamStarted.get() && isRetryable(e))
                // 재시도 소진 시 원래 예외를 그대로 던짐
                .onRetryExhaustedThrow((spec, signal) -> signal.failure());
    }

    public Retry embeddingRetry() {
        return Retry.backoff(EMBEDDING_MAX_RETRIES, EMBEDDING_BACKOFF)
                .jitter(EMBEDDING_JITTER)
                .filter(this::isRetryable)
                .onRetryExhaustedThrow((spec, signal) -> signal.failure());
    }
}
