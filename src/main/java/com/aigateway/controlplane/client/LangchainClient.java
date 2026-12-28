package com.aigateway.controlplane.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.aigateway.controlplane.config.IntegrationProperties;
import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ServerErrorCode;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
public class LangchainClient {

    private static final String TX_ID_HEADER = "X-Transaction-Id";

    private final WebClient langchainWebClient;

    public LangchainClient(WebClient langchainWebClient, IntegrationProperties props) {
        this.langchainWebClient = langchainWebClient;
        this.langchainBaseUrl = props.getLangchain().getBaseUrl() == null ? "" : props.getLangchain().getBaseUrl().trim();
    }

    private final String langchainBaseUrl;

    private void requireConfigured() {
        if (langchainBaseUrl.isBlank()) {
            throw new BizException(ServerErrorCode.QA_ORCHESTRATION_ERROR);
        }
    }

    public Mono<ConversationContextResponse> fetchContext(String sessionId, String transactionId) {
        requireConfigured();
        return langchainWebClient.get()
                .uri("/api/conversation/{sessionId}/context", sessionId)
                .header(TX_ID_HEADER, transactionId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response ->
                        response.bodyToMono(String.class).defaultIfEmpty("")
                                .flatMap(body -> {
                                    log.error("[QA][{}] langchain context failed status={} body={}",
                                            transactionId, response.statusCode(), body);
                                    return Mono.error(new BizException(ServerErrorCode.LANGCHAIN_CONTEXT_ERROR));
                                })
                )
                .bodyToMono(ConversationContextResponse.class)
                .onErrorResume(WebClientResponseException.class, e -> {
                    log.error("[QA][{}] langchain context error status={} body={}",
                            transactionId, e.getStatusCode(), e.getResponseBodyAsString());
                    return Mono.error(new BizException(ServerErrorCode.LANGCHAIN_CONTEXT_ERROR));
                });
    }

    public Mono<Void> appendTurn(
            String sessionId,
            String transactionId,
            String userContent,
            String assistantContent,
            Map<String, Object> userMetadata,
            Map<String, Object> assistantMetadata
    ) {
        requireConfigured();
        String user = userContent == null ? "" : userContent.trim();
        String assistant = assistantContent == null ? "" : assistantContent.trim();
        if (user.isBlank() || assistant.isBlank()) {
            return Mono.error(new BizException(ServerErrorCode.QA_ORCHESTRATION_ERROR));
        }

        Map<String, Object> body = new HashMap<>();
        body.put("userContent", user);
        body.put("assistantContent", assistant);
        body.put("userMetadata", userMetadata != null ? userMetadata : Map.of());
        body.put("assistantMetadata", assistantMetadata != null ? assistantMetadata : Map.of());

        return langchainWebClient.post()
                .uri("/api/conversation/{sessionId}/turn", sessionId)
                .header(TX_ID_HEADER, transactionId)
                .bodyValue(body)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response ->
                        response.bodyToMono(String.class).defaultIfEmpty("")
                                .flatMap(errBody -> {
                                    log.error("[QA][{}] langchain turn append failed status={} body={}",
                                            transactionId, response.statusCode(), errBody);
                                    return Mono.error(new BizException(ServerErrorCode.LANGCHAIN_TURN_APPEND_ERROR));
                                })
                )
                .bodyToMono(ConversationTurnResponse.class)
                .flatMap(res -> {
                    if (res == null || !res.isAppended()) {
                        log.error("[QA][{}] langchain turn append rejected sessionId={}", transactionId, sessionId);
                        return Mono.error(new BizException(ServerErrorCode.LANGCHAIN_TURN_APPEND_ERROR));
                    }
                    log.info("[QA][{}] conversation turn appended via langchain sessionId={} userLen={} answerLen={}",
                            transactionId, sessionId, user.length(), assistant.length());
                    return Mono.empty();
                })
                .onErrorResume(WebClientResponseException.class, e -> {
                    log.error("[QA][{}] langchain turn append error status={} body={}",
                            transactionId, e.getStatusCode(), e.getResponseBodyAsString());
                    return Mono.error(new BizException(ServerErrorCode.LANGCHAIN_TURN_APPEND_ERROR));
                })
                .then();
    }

    public static String newLangchainTransactionId() {
        return UUID.randomUUID().toString();
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ConversationContextResponse {
        private List<ConversationMessage> messages;
        private List<ConversationQuestion> questions;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ConversationMessage {
        private String role;
        private String content;
        private Map<String, Object> metadata;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ConversationQuestion {
        private String content;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ConversationTurnResponse {
        private String sessionId;
        private boolean appended;
    }
}
