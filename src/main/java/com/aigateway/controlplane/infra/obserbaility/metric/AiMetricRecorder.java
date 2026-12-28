package com.aigateway.controlplane.infra.obserbaility.metric;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AiMetricRecorder {
    private final MeterRegistry meterRegistry;

    public void recordTokens(String provider, String model,
                             Integer input, Integer output, Integer cached) {
        String normalizedProvider = normalizeProvider(provider);
        if (input != null && input > 0) {
            recordTokenMetric(normalizedProvider, model, "input", input);
        }
        if (output != null && output > 0) {
            recordTokenMetric(normalizedProvider, model, "output", output);
        }
        if (cached != null && cached > 0) {
            recordTokenMetric(normalizedProvider, model, "cached", cached);
        }
    }

    public void recordRequest(String provider, String model) {
        Counter.builder("ai_requests_by_model_total")
                .tag("service_name", normalizeProvider(provider))
                .tag("ai_model", model)
                .description("Total requests by AI model")
                .register(meterRegistry)
                .increment();
    }

    public void recordError(String provider, Throwable error) {
        Counter.builder("ai_requests_error_total")
                .tag("service_name", normalizeProvider(provider))
                .tag("error_type", error.getClass().getSimpleName())
                .description("Total AI request errors")
                .register(meterRegistry)
                .increment();
    }

    private void recordTokenMetric(String provider, String model,
                                   String type, long count) {
        if (count > 0) {
            Counter.builder("ai_tokens_used_total")
                    .tag("service_name", provider)
                    .tag("ai_model", model)
                    .tag("token_type", type)
                    .description("Total AI tokens used")
                    .register(meterRegistry)
                    .increment(count);
        }
    }

    private String normalizeProvider(String provider) {
        return provider == null ? "unknown" : provider.toLowerCase();
    }
}
