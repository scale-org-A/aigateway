package com.aigateway.controlplane.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Hooks;

/**
 * Observability 설정
 * - Reactor Context Propagation 활성화
 * - Observation/Tracing Context가 Reactor chain을 통해 자동 전파됨
 * - MDC (Mapped Diagnostic Context)에 trace_id/span_id 자동 주입
 * - Prometheus Exemplars 활성화 (메트릭과 트레이스 연결)
 *
 * Note: ObservationRegistry와 Exemplars는 Spring Boot Auto-configuration에 의해 자동 설정됨
 * application.yml의 management.prometheus.metrics.export.exemplars.enabled=true 설정으로 활성화
 */
@Slf4j
@Configuration
public class ObservabilityConfig {

    @PostConstruct
    public void enableContextPropagation() {
        // Reactor Context Propagation 활성화
        // ThreadLocal (MDC 포함)과 Reactor Context 간 자동 전파
        Hooks.enableAutomaticContextPropagation();
        log.info("✅ Reactor Context Propagation 활성화 완료");
        log.info("✅ Prometheus Exemplars는 application.yml 설정으로 자동 활성화됨");
    }
}