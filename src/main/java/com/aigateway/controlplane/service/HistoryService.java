package com.aigateway.controlplane.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.aigateway.controlplane.domain.dto.AiCallPromptLogDTO;
import com.aigateway.controlplane.domain.dto.AiCallMetadataDTO;
import com.aigateway.controlplane.domain.dto.EmbeddingPromptLogDTO;
import com.aigateway.controlplane.domain.dto.EmbeddingResponseDTO;
import com.aigateway.controlplane.domain.dto.StreamChunkDTO;
import com.aigateway.controlplane.exception.BizException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.OffsetDateTime;

@Slf4j
@Service
@AllArgsConstructor
public class HistoryService {

    private final ObjectMapper objectMapper;

    // MULTIMODAL(chat) 로그 → dev-api-transaction-* 인덱스
    private static final Logger promptLogger = LoggerFactory.getLogger("AI_PROMPT_LOGGER");
    // EMBEDDING 로그 → dev-api-embedding-* 인덱스 (logger_name으로 Logstash에서 분기)
    private static final Logger embeddingLogger = LoggerFactory.getLogger("AI_EMBEDDING_LOGGER");

    public AiCallMetadataDTO createMetadata(String transactionId, String userApiKey, String serviceName, String serviceId) {
        return AiCallMetadataDTO.builder()
                .transactionId(transactionId)
                .userAccessKey(userApiKey)
                .serviceName(serviceName)
                .serviceId(serviceId)
                .requestTime(OffsetDateTime.now())
                .statusCode("PENDING")
                .build();
    }

    public void updateSuccess(AiCallMetadataDTO metadata, StreamChunkDTO chunk) {
        long input = chunk.getInputTokensOrZero();
        long cached = chunk.getCachedTokensOrZero();
        long output = chunk.getOutputTokensOrZero();

        metadata.setResponseTime(OffsetDateTime.now());
        metadata.setStatusCode("SUCCESS");
        metadata.setLatencyMs(calculateLatency(metadata));
        metadata.setOutputTokens((int) output);
        metadata.setInputTokens((int) (input + cached));
        metadata.setTotalTokens((int) (input + cached + output));
    }

    /**
     * 임베딩 성공 메타데이터 업데이트
     * - outputTokens 없음 (임베딩은 벡터만 반환)
     * - Gemini는 inputTokens null → 0 처리
     */
    public void updateSuccess(AiCallMetadataDTO metadata, EmbeddingResponseDTO dto) {
        int inputTokens = dto.getInputTokens() != null ? dto.getInputTokens() : 0;

        metadata.setResponseTime(OffsetDateTime.now());
        metadata.setStatusCode("SUCCESS");
        metadata.setLatencyMs(calculateLatency(metadata));
        metadata.setInputTokens(inputTokens);
        metadata.setTotalTokens(inputTokens);
    }

    /**
     * 실패 메타데이터 업데이트
     * 참고: 호출자(AIGatewayService)가 TracingContext.runWithMdc() 내에서 호출
     */
    public void updateFailure(AiCallMetadataDTO metadata, Throwable error) {
        metadata.setResponseTime(OffsetDateTime.now());
        metadata.setStatusCode("FAIL");
        metadata.setErrorCode(extractErrorCode(error));
        metadata.setErrorMessage(error.getMessage());
        metadata.setLatencyMs(calculateLatency(metadata));
        log.warn("AI 호출 실패: txnId={}, error={}", metadata.getTransactionId(), error.getMessage());
    }

    /**
     * 취소 메타데이터 업데이트
     * 참고: 호출자(AIGatewayService)가 TracingContext.runWithMdc() 내에서 호출
     */
    public void updateCancel(AiCallMetadataDTO metadata) {
        metadata.setResponseTime(OffsetDateTime.now());
        metadata.setStatusCode("CANCEL");
        metadata.setLatencyMs(calculateLatency(metadata));
        log.info("AI 호출 취소: txnId={}", metadata.getTransactionId());
    }

    /**
     * MULTIMODAL(chat) 호출 이력 로깅
     * AI_PROMPT_LOGGER → dev-api-transaction-* 인덱스
     */
    public void logChatHistory(AiCallMetadataDTO metadata, String systemPrompt, String userPrompt, String responsePrompt) {
        String txid = metadata.getTransactionId();

        try {
            AiCallPromptLogDTO logDto = AiCallPromptLogDTO.builder()
                    .transactionId(txid)
                    .userAccessKey(metadata.getUserAccessKey())
                    .serviceId(metadata.getServiceId())
                    .serviceName(metadata.getServiceName())
                    .modelId(metadata.getModelId())
                    .modelCode(metadata.getModelCode())
                    .aiApiKey(metadata.getAiApiKey())
                    .requestSystemPrompt(systemPrompt)
                    .requestUserPrompt(userPrompt)
                    .requestAt(metadata.getRequestTime())
                    .responseAt(metadata.getResponseTime())
                    .statusCode(metadata.getStatusCode())
                    .latencyMs(metadata.getLatencyMs())
                    .errorCode(metadata.getErrorCode())
                    .errorMessage(metadata.getErrorMessage())
                    .responsePrompt(responsePrompt)
                    .inputTokens(metadata.getInputTokens())
                    .outputTokens(metadata.getOutputTokens())
                    .totalTokens(metadata.getTotalTokens())
                    .build();

            String json = objectMapper.writeValueAsString(logDto);
            promptLogger.info(json);
            log.debug("elk 적재 데이터 = {}", json);
            log.debug("히스토리 로그 전송 완료: txnId={}", txid);

        } catch (Exception e) {
            log.error("히스토리 로그 전송 실패: txnId={}, error={}", txid, e.getMessage());
        }
    }

    /**
     * EMBEDDING 호출 이력 로깅
     * AI_EMBEDDING_LOGGER → dev-api-embedding-* 인덱스
     */
    public void logEmbeddingHistory(AiCallMetadataDTO metadata, int itemCount) {
        String txid = metadata.getTransactionId();

        try {
            EmbeddingPromptLogDTO logDto = EmbeddingPromptLogDTO.builder()
                    .transactionId(txid)
                    .userAccessKey(metadata.getUserAccessKey())
                    .serviceId(metadata.getServiceId())
                    .serviceName(metadata.getServiceName())
                    .modelId(metadata.getModelId())
                    .modelCode(metadata.getModelCode())
                    .aiApiKey(metadata.getAiApiKey())
                    .requestAt(metadata.getRequestTime())
                    .responseAt(metadata.getResponseTime())
                    .statusCode(metadata.getStatusCode())
                    .latencyMs(metadata.getLatencyMs())
                    .errorCode(metadata.getErrorCode())
                    .inputTokens(metadata.getInputTokens())
                    .totalTokens(metadata.getTotalTokens())
                    .itemCount(itemCount)
                    .build();

            String json = objectMapper.writeValueAsString(logDto);
            embeddingLogger.info(json);
            log.debug("elk 적재 데이터 = {}", json);
            log.debug("히스토리 로그 전송 완료: txnId={}", txid);

        } catch (Exception e) {
            log.error("히스토리 로그 전송 실패: txnId={}, error={}", txid, e.getMessage());
        }
    }

    private Long calculateLatency(AiCallMetadataDTO metadata) {
        if (metadata.getRequestTime() == null || metadata.getResponseTime() == null) return null;
        return Duration.between(metadata.getRequestTime(), metadata.getResponseTime()).toMillis();
    }

    private String extractErrorCode(Throwable error) {
        if (error instanceof BizException be) return be.getErrorCode().code();
        return "INTERNAL_ERROR";
    }
}