package com.aigateway.controlplane.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.aigateway.controlplane.config.AiServiceProperties;
import com.aigateway.controlplane.domain.claude.request.ClaudeTextRequest;
import com.aigateway.controlplane.domain.gemini.request.GenerateContentRequest;
import com.aigateway.controlplane.domain.openai.responses.request.OpenAIResponsesRequest;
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
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.http.codec.ServerSentEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeoutException;

/**
 * AI 서비스 API 호출 어댑터
 * <p>
 * application.yml의 고정 설정(URL, 헤더)을 사용하여 AI 서비스 API를 호출합니다.
 * 설정 변경 시 ConfigRefreshedEvent를 리스닝하여 WebClient를 자동으로 재생성합니다. (핫스왑)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiServiceAdapter {

    private final WebClientFactory webClientFactory;
    private final AiServiceProperties aiServiceProperties;  // application.yml (고정 설정: URL, 헤더 등)
    private final ErrorCodeMapper errorCodeMapper;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private WebClient webClient;

    @PostConstruct
    public void init() {
        this.webClient = webClientFactory.createWebClient();
        log.info("✅ AiServiceAdapter - WebClient 초기화 완료");
    }

    @EventListener
    public void onCacheWarmedUp(ConfigRefreshedEvent event) {
        this.webClient = webClientFactory.createWebClient();
        log.info("✅ Cache warmed up -> WebClient 재생성");
    }

    /**
     * AI 서비스 API 스트리밍 호출 라우팅
     *
     * @param serviceName AI 서비스명 ("openai", "gemini", "claude")
     * @param model       모델명
     * @param requestDTO  AI 서비스별 요청 DTO
     * @param apiKey      복호화된 API 키
     * @return SSE 청크 스트림 (JSON 문자열)
     */
    public Flux<String> callAiServiceApi(String serviceName, String model, Object requestDTO, String apiKey) {
        //log.debug("Calling {} API (streaming) with model: {}", serviceName, model);

        return switch (serviceName.toLowerCase()) {
            case "openai" -> callOpenAIStream((OpenAIResponsesRequest) requestDTO, apiKey);
            case "gemini" -> callGeminiStream((GenerateContentRequest) requestDTO, model, apiKey);
            case "claude" -> callClaudeStream((ClaudeTextRequest) requestDTO, apiKey);
            default -> {
                log.warn("Unsupported AI service: {}", serviceName);
                yield Flux.error(new BizException(ClientErrorCode.UNSUPPORTED_AI_SERVICE));
            }
        };
    }

    /**
     * OpenAI Responses API 스트리밍 호출
     *
     * @param request OpenAIResponsesRequest (stream: true로 설정됨)
     * @param apiKey  API 키 (복호화된 상태)
     * @return Flux<String> SSE 데이터 스트림 (JSON 문자열)
     */
    private Flux<String> callOpenAIStream(OpenAIResponsesRequest request, String apiKey) {
        AiServiceProperties.OpenAI config = aiServiceProperties.getOpenai();

        Flux<String> stream = webClient.post()
                .uri(config.getFullUrl())
                .header(config.getAuthHeader(), config.getAuthPrefix() + apiKey)
                .bodyValue(request)
                .retrieve()
                .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {})
                .mapNotNull(ServerSentEvent::data)
                .filter(data -> !data.trim().isEmpty());

        return withErrorHandling(stream, "openai");
    }

    /**
     * Gemini API 스트리밍 호출 (application.yml 고정 설정 사용)
     *
     * @param request GenerateContentRequest
     * @param model   모델명 (URL에 포함됨)
     * @param apiKey  API 키 (Query Parameter로 전달)
     * @return Flux<String> SSE 청크 스트림 (JSON 문자열)
     */
    private Flux<String> callGeminiStream(GenerateContentRequest request, String model, String apiKey) {
        // application.yml에서 고정 설정 조회
        AiServiceProperties.Gemini config = aiServiceProperties.getGemini();

        // ✅ Gemini streaming 활성화: alt=sse 파라미터 추가
        String url = config.getFullUrl(model) + "?" + config.getAuthParamName() + "=" + apiKey + "&alt=sse";

        Flux<String> stream = webClient.post()
                .uri(url)
                .bodyValue(request)
                .retrieve()
                .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {
                })
                .mapNotNull(ServerSentEvent::data)
                .filter(data -> data != null && !data.trim().isEmpty());

        return withErrorHandling(stream, "gemini");
    }

    /**
     * Claude API 스트리밍 호출 (application.yml 고정 설정 사용)
     * <p>
     * Claude 스트리밍은 여러 이벤트 타입으로 구성됨:
     * - event: message_start
     * - event: content_block_delta
     * - event: message_delta
     * - event: message_stop
     *
     * @param request CreateMessageRequest (stream: true로 설정됨)
     * @param apiKey  API 키 (복호화된 상태)
     * @return Flux<String> SSE 청크 스트림 (JSON 문자열)
     */
    private Flux<String> callClaudeStream(ClaudeTextRequest request, String apiKey) {
        AiServiceProperties.Claude config = aiServiceProperties.getClaude();

        var requestSpec = webClient.post()
                .uri(config.getFullUrl())
                .header(config.getAuthHeader(), apiKey)
                .header(config.getVersionHeader(), config.getApiVersion());

        Flux<String> stream = requestSpec
                .bodyValue(request)
                .retrieve()
                .bodyToFlux(String.class);

        if (config.isWebSearchEnabled()) {
            stream = filterClaudeNonTextDeltas(stream);
        }

        return withErrorHandling(stream, "claude");
    }

    /**
     * Claude 웹 검색 활성화 시 텍스트 블록의 text_delta만 통과시키는 stateful 필터.
     * content_block_start 이벤트로 블록 인덱스별 타입을 추적하고,
     * content_block_delta에서 텍스트 블록이 아닌 경우(tool_use, tool_result)와
     * input_json_delta(검색 쿼리 JSON)를 제거한다.
     */
    private Flux<String> filterClaudeNonTextDeltas(Flux<String> stream) {
        // scan으로 블록 인덱스 → 타입 맵을 스트림 상태로 유지
        return stream
                .scan(new ClaudeBlockState(), ClaudeBlockState::accumulate)
                .skip(1) // scan 초기 seed 제거
                .filter(ClaudeBlockState::shouldForward)
                .map(ClaudeBlockState::getLine);
    }

    /** Claude 웹 검색용 스트림 상태 추적기 */
    private static class ClaudeBlockState {
        private final Map<Integer, String> blockTypes = new HashMap<>();
        private String line = "";
        private boolean forward = true;

        ClaudeBlockState accumulate(String raw) {
            this.line = raw;
            try {
                JsonNode node = MAPPER.readTree(raw);
                String eventType = node.path("type").asText("");

                switch (eventType) {
                    case "content_block_start" -> {
                        int index = node.path("index").asInt();
                        String blockType = node.path("content_block").path("type").asText("text");
                        blockTypes.put(index, blockType);
                        forward = true;
                    }
                    case "content_block_delta" -> {
                        int index = node.path("index").asInt();
                        String deltaType = node.path("delta").path("type").asText("");
                        String blockType = blockTypes.getOrDefault(index, "text");
                        // text 블록의 text_delta만 통과
                        forward = "text_delta".equals(deltaType) && "text".equals(blockType);
                    }
                    default -> forward = true;
                }
            } catch (Exception e) {
                forward = true;
            }
            return this;
        }

        boolean shouldForward() { return forward; }
        String getLine() { return line; }
    }

    /**
     * 공통 에러 처리 적용
     */
    private <T> Flux<T> withErrorHandling(Flux<T> flux, String serviceName) {
        return flux
                .onErrorMap(WebClientResponseException.class, e -> {
                    int status = e.getStatusCode().value();
                    String body = e.getResponseBodyAsString();
                    log.error("withErrorHandling:" + body);

                    // 429인데 quota/billing 관련이면 INSUFFICIENT_QUOTA로 처리
                    if (status == 429 && isQuotaExhausted(body)) {
                        return new BizException(AiServiceErrorCode.INSUFFICIENT_QUOTA);
                    }

                    BaseErrorCode errorCode = errorCodeMapper.fromHttpStatus(status);
                    log.error("AI service error: service={}, status={}, body={}",
                            serviceName, status, body);
                    return new BizException(errorCode);
                })
                .onErrorMap(TimeoutException.class, e ->
                        new BizException(AiServiceErrorCode.TIMEOUT))
                .onErrorMap(e -> !(e instanceof BizException), e ->
                        new BizException(AiServiceErrorCode.UNAVAILABLE));
    }
    /**
     * 429 에러이면서 잔액 부족인 경우
     * 에러 바디에서 문자열 추출 후 파싱
     */
    private boolean isQuotaExhausted(String body) {
        if (body == null) return false;
        String lower = body.toLowerCase();
        return lower.contains("quota")
                || lower.contains("billing")
                || lower.contains("plan");
    }
}
