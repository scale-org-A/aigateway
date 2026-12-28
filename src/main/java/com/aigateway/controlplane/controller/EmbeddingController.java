package com.aigateway.controlplane.controller;

import com.aigateway.controlplane.domain.dto.EmbeddingInBoundDTO;
import com.aigateway.controlplane.domain.dto.EmbeddingOutboundDTO;
import com.aigateway.controlplane.infra.obserbaility.metric.AiMetricRecorder;
import com.aigateway.controlplane.service.AIGatewayService;
import com.aigateway.controlplane.tracing.TracingContext;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.observation.contextpropagation.ObservationThreadLocalAccessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

/**
 * Embedding 전용 컨트롤러
 * - RAG → aigateway 내부 호출
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Slf4j
public class EmbeddingController {

    private final AIGatewayService aiGatewayService;
    private final ObservationRegistry observationRegistry;
    private final AiMetricRecorder aiMetricRecorder;

    /**
     * Embedding 요청 처리
     * POST /api/ai/embedding
     *
     * @param request 임베딩 요청 DTO (input 텍스트 목록)
     * @return EmbeddingResponseDTO (벡터 + 메타데이터)
     */
    @PostMapping("/{aiServiceName}/embedding/request")
    public Mono<EmbeddingOutboundDTO> embed(
            @RequestHeader("X-API-Key") String userApiKey,
            @RequestHeader("X-Transaction-Id") String transactionId,
            @RequestBody EmbeddingInBoundDTO request,
            @PathVariable String aiServiceName) {

        // Observation 생성 - Micrometer Tracing 연동, ai_provider 태그는 여기서 고정
        // (ai_model은 응답 받은 후 doOnSuccess에서 추가 - 요청 시점엔 모델명 미확정)
        Observation observation = Observation.createNotStarted("aigateway.embedding", observationRegistry)
                .lowCardinalityKeyValue("ai_provider", aiServiceName);

        observation.start();

        return TracingContext.deferWithMdc(ctx ->
                        aiGatewayService.processEmbeddingRequest(request, userApiKey, aiServiceName, transactionId)
                                .doOnSuccess(response -> {
                                    String model = response.getModel();

                                    // Trace 태그 추가 - Grafana Tempo에서 ai_model 기준 필터링 가능
                                    observation.lowCardinalityKeyValue("ai_model", model);

                                    // Prometheus 메트릭 적재
                                    // ai_tokens_used_total{service_name, ai_model, token_type="input"} 카운터 증가
                                    // embedding은 output/cached 없으므로 null 처리 (recordTokens 내부에서 null 스킵)
                                    aiMetricRecorder.recordTokens(aiServiceName, model, response.getInputTokens(), null, null);

                                    // ai_requests_by_model_total{service_name, ai_model} 카운터 증가
                                    aiMetricRecorder.recordRequest(aiServiceName, model);

                                    log.info("Embedding completed - service={}, model={}, inputTokens={}",
                                            aiServiceName, model, response.getInputTokens());
                                })
                                .doOnError(error -> TracingContext.runWithMdc(ctx, () -> {
                                    // Observation에 에러 기록 - Trace에 에러 상태 반영
                                    observation.error(error);
                                    // ai_requests_error_total{service_name, error_type} 카운터 증가
                                    aiMetricRecorder.recordError(aiServiceName, error);
                                    log.error("Embedding failed - service={}, error={}", aiServiceName, error.getMessage());
                                }))
                                .doFinally(signal -> TracingContext.runWithMdc(ctx, () ->
                                        // Observation 종료 - Trace span 닫힘, 레이턴시 측정 완료
                                        observation.stop()
                                ))
                ).contextWrite(TracingContext.putTransactionId(transactionId))
                // Reactor Context에 Observation 주입 - 하위 Mono/Flux에서 자동 전파
                .contextWrite(context -> context.put(ObservationThreadLocalAccessor.KEY, observation));
    }
}
