package com.aigateway.controlplane.controller;

import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aigateway.controlplane.domain.dto.InBoundDTO;
import com.aigateway.controlplane.domain.dto.StreamChunkDTO;
import com.aigateway.controlplane.infra.obserbaility.metric.AiMetricRecorder;
import com.aigateway.controlplane.service.AIGatewayService;
import com.aigateway.controlplane.tracing.TracingContext;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.observation.contextpropagation.ObservationThreadLocalAccessor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;


/**
 * AI Gateway REST API Controller
 * <p>
 * 외부 클라이언트의 AI 요청을 받아 처리합니다.
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Slf4j
public class AIController {
    private final AIGatewayService aiGatewayService;
    private final ObservationRegistry observationRegistry;
    private final AiMetricRecorder aiMetricRecorder;

    /**
     * AI 채팅 요청 처리
     *
     * @param userApiKey 사용자 API 키 (헤더)
     * @param request    AI 요청 DTO
     * @return AI 응답 DTO
     */
    @PostMapping(value = "/{aiServiceName}/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<StreamChunkDTO> chat(
            ServerHttpRequest serverRequest,
            @RequestHeader("X-API-Key") String userApiKey,
            @RequestHeader("X-Transaction-Id") String transactionId,
            @PathVariable String aiServiceName,
            @RequestBody InBoundDTO request
    ) {
        // Observation 생성 및 시작
        Observation observation = Observation.createNotStarted("aigateway.request", observationRegistry)
                .lowCardinalityKeyValue("http_method", serverRequest.getMethod().name())
                .lowCardinalityKeyValue("ai_provider", aiServiceName);

        observation.start();

        // deferContextual로 래핑하여 doFinally에서 MDC 동기화 가능하게 함
        Flux<StreamChunkDTO> stream = aiGatewayService.processStreamRequest(request, userApiKey, aiServiceName, transactionId);

        return TracingContext.deferFluxWithMdc(ctx ->
                stream
                        .doOnNext(chunk -> {
                            // 첫 청크
                            if (chunk.getUserNo() != null) {
                                observation.highCardinalityKeyValue("user_no", chunk.getUserNo());
                            }
                            if (chunk.getIsLast() == true && chunk.getOutputTokens() != null) {
                                String model = chunk.getModel();
                                // trace tag
                                observation.lowCardinalityKeyValue("ai_model", chunk.getModel());
                                // metric
                                aiMetricRecorder.recordTokens(aiServiceName, model,
                                        chunk.getInputTokens(),
                                        chunk.getOutputTokens(),
                                        chunk.getCachedTokens());
                                aiMetricRecorder.recordRequest(aiServiceName, model);

                                log.info("Chat completed - service={}, tokens(in={}, cached={}, out={})",
                                        aiServiceName,
                                        chunk.getInputTokens(),
                                        chunk.getCachedTokens(),
                                        chunk.getOutputTokens());
                            }
                        })
                        .doOnError(error -> TracingContext.runWithMdc(ctx, () -> {
                            observation.error(error);

                            // 에러 메트릭 기록
                            String errorType = error.getClass().getSimpleName();
                            aiMetricRecorder.recordError(aiServiceName, error);

                            log.error("AI request failed - service={}, error={}, message={}",
                                    aiServiceName, errorType, error.getMessage());
                        }))
                        .doFinally(signal -> TracingContext.runWithMdc(ctx, () -> {
                            log.debug("Stream closed: service={}", aiServiceName);
                            observation.stop();
                        }))
        ).contextWrite(context -> context.put(ObservationThreadLocalAccessor.KEY, observation));
    }

}
