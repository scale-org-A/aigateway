package com.aigateway.controlplane.service;

import com.aigateway.controlplane.config.AiServiceProperties;
import com.aigateway.controlplane.domain.gemini.request.BatchEmbedContentsRequest;
import com.aigateway.controlplane.domain.openai.embedding.request.EmbeddingRequest;
import com.aigateway.controlplane.event.ConfigRefreshedEvent;
import com.aigateway.controlplane.exception.AiServiceErrorCode;
import com.aigateway.controlplane.exception.BaseErrorCode;
import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ClientErrorCode;
import com.aigateway.controlplane.infra.webclient.factory.WebClientFactory;
import com.aigateway.controlplane.policy.ErrorCodeMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.concurrent.TimeoutException;

/**
 * Embedding 전용 AI 서비스 API 어댑터
 * - 비스트리밍 (Mono<String> 반환)
 * - OpenAI: POST /v1/embeddings
 * - Gemini: POST /v1beta/models/{model}:batchEmbedContents
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingAiServiceAdapter {

    private final WebClientFactory webClientFactory;
    private final AiServiceProperties aiServiceProperties;
    private final ErrorCodeMapper errorCodeMapper;

    private WebClient webClient;

    @PostConstruct
    public void init() {
        this.webClient = webClientFactory.createWebClient();
        log.info("✅ EmbeddingAiServiceAdapter - WebClient 초기화 완료");
    }

    @EventListener
    public void onCacheWarmedUp(ConfigRefreshedEvent event) {
        this.webClient = webClientFactory.createWebClient();
        log.info("✅ Cache warmed up -> EmbeddingAiServiceAdapter WebClient 재생성");
    }

    /**
     * Embedding API 호출 라우팅
     *
     * @param serviceName AI 서비스명 ("openai" / "gemini")
     * @param model       모델 코드
     * @param requestDTO  provider별 요청 DTO
     * @param apiKey      복호화된 API 키
     * @return raw JSON 응답 문자열
     */
    public Mono<String> callEmbeddingApi(String serviceName, String model, Object requestDTO, String apiKey) {
        return switch (serviceName.toLowerCase()) {
            case "openai" -> callOpenAIEmbedding((EmbeddingRequest) requestDTO, apiKey);
            case "gemini" -> callGeminiEmbedding((BatchEmbedContentsRequest) requestDTO, model, apiKey);
            default -> {
                log.warn("Unsupported AI service for embedding: {}", serviceName);
                yield Mono.error(new BizException(ClientErrorCode.UNSUPPORTED_AI_SERVICE));
            }
        };
    }

    /**
     * OpenAI Embeddings API 호출
     * POST https://api.openai.com/v1/embeddings
     */
    private Mono<String> callOpenAIEmbedding(EmbeddingRequest request, String apiKey) {
        AiServiceProperties.OpenAI config = aiServiceProperties.getOpenai();

        Mono<String> response = webClient.post()
                .uri(config.getEmbeddingUrl())
                .header(config.getAuthHeader(), config.getAuthPrefix() + apiKey)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(String.class);

        return withErrorHandling(response, "openai");
    }

    /**
     * Gemini batchEmbedContents API 호출
     * POST https://generativelanguage.googleapis.com/v1beta/models/{model}:batchEmbedContents
     */
    private Mono<String> callGeminiEmbedding(BatchEmbedContentsRequest request, String model, String apiKey) {
        AiServiceProperties.Gemini config = aiServiceProperties.getGemini();

        String url = config.getEmbeddingUrl(model) + "?" + config.getAuthParamName() + "=" + apiKey;

        Mono<String> response = webClient.post()
                .uri(url)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(String.class);

        return withErrorHandling(response, "gemini");
    }

    /**
     * 공통 에러 처리
     */
    private Mono<String> withErrorHandling(Mono<String> mono, String serviceName) {
        return mono
                .onErrorMap(WebClientResponseException.class, e -> {
                    int status = e.getStatusCode().value();
                    String body = e.getResponseBodyAsString();

                    if (status == 429 && isQuotaExhausted(body)) {
                        return new BizException(AiServiceErrorCode.INSUFFICIENT_QUOTA);
                    }

                    BaseErrorCode errorCode = errorCodeMapper.fromHttpStatus(status);
                    log.error("Embedding API error: service={}, status={}, body={}", serviceName, status, body);
                    return new BizException(errorCode);
                })
                .onErrorMap(TimeoutException.class, e ->
                        new BizException(AiServiceErrorCode.TIMEOUT))
                .onErrorMap(e -> !(e instanceof BizException), e ->
                        new BizException(AiServiceErrorCode.UNAVAILABLE));
    }

    private boolean isQuotaExhausted(String body) {
        if (body == null) return false;
        String lower = body.toLowerCase();
        return lower.contains("quota") || lower.contains("billing") || lower.contains("plan");
    }
}