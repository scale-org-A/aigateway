package com.aigateway.controlplane.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.aigateway.controlplane.domain.dto.*;
import com.aigateway.controlplane.tracing.TracingContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

    private final ReactiveStringRedisTemplate reactiveStringRedisTemplate;
    private final ObjectMapper objectMapper;

    private static final String TOKEN_STREAM_KEY = "token:usage:stream";

    /**
     * AI 호출 토큰 사용량 이벤트 발행
     * 마지막 청크이고 totalTokens > 0 인 경우에만 발행
     */
    public Mono<Void> updateTokenUsage(UserContext userContext, StreamChunkDTO streamChunkDTO, AiCallMetadataDTO metadata) {
        if (streamChunkDTO == null || !streamChunkDTO.getIsLast()) {
            log.debug("마지막 청크가 아니므로 토큰 업데이트 스킵");
            return Mono.empty();
        }

        int totalTokens = streamChunkDTO.getInputTokensOrZero()
                + streamChunkDTO.getOutputTokensOrZero()
                + streamChunkDTO.getCachedTokensOrZero();

        if (totalTokens <= 0) {
            log.warn("토큰 사용량이 0이므로 업데이트 스킵: userApiKey={}", maskApiKey(userContext.getUserConfig().getUakId()));
            return Mono.empty();
        }

        return TracingContext.deferWithMdc(ctx -> {
            String txid = TracingContext.getTransactionIdOrDefault(ctx, "UNKNOWN");

            TokenUsageEvent event = TokenUsageEvent.builder()
                    .transactionId(metadata.getTransactionId())
                    .userNo(userContext.getUserConfig().getUserNo())
                    .uakId(userContext.getUserConfig().getUakId())
                    .serviceName(streamChunkDTO.getProvider())
                    .modelCode(streamChunkDTO.getModel())
                    .inputTokens(streamChunkDTO.getCachedTokensOrZero() + streamChunkDTO.getInputTokensOrZero())
                    .outputTokens(streamChunkDTO.getOutputTokensOrZero())
                    .totalTokens(streamChunkDTO.getTotalTokensOrZero())
                    .timestamp(streamChunkDTO.getTimestamp())
                    .serviceId(metadata.getServiceId())
                    .modelId(metadata.getModelId())
                    .build();

            return publishToStream(event, txid, userContext.getUserConfig().getUserNo(), totalTokens);
        });
    }

    /**
     * 임베딩 토큰 사용량 이벤트 발행
     * Gemini는 inputTokens null → 발행 스킵
     */
    public Mono<Void> updateEmbeddingTokenUsage(UserContext userContext, EmbeddingResponseDTO dto, AiCallMetadataDTO metadata) {
        if (dto.getInputTokens() == null || dto.getInputTokens() <= 0) {
            if (!"gemini".equalsIgnoreCase(metadata.getServiceName())) {
                log.warn("임베딩 토큰 정보 없음, 발행 스킵: serviceName={}, uakId={}",
                        metadata.getServiceName(), maskApiKey(userContext.getUserConfig().getUakId()));
            }
            return Mono.empty();
        }

        return TracingContext.deferWithMdc(ctx -> {
            String txid = TracingContext.getTransactionIdOrDefault(ctx, "UNKNOWN");

            TokenUsageEvent event = TokenUsageEvent.builder()
                    .transactionId(metadata.getTransactionId())
                    .userNo(userContext.getUserConfig().getUserNo())
                    .uakId(userContext.getUserConfig().getUakId())
                    .serviceName(metadata.getServiceName())
                    .modelCode(metadata.getModelCode())
                    .inputTokens(dto.getInputTokens())
                    .outputTokens(0)
                    .totalTokens(dto.getInputTokens())
                    .timestamp(java.time.LocalDateTime.now())
                    .serviceId(metadata.getServiceId())
                    .modelId(metadata.getModelId())
                    .build();

            return publishToStream(event, txid, userContext.getUserConfig().getUserNo(), dto.getInputTokens());
        });
    }

    /**
     * Redis Stream XADD 발행 공통 메서드
     * 메시지 형식: {"data": "<TokenUsageEvent JSON>"}
     */
    private Mono<Void> publishToStream(TokenUsageEvent event, String txid, String userNo, int totalTokens) {
        try {
            String json = objectMapper.writeValueAsString(event);
            return reactiveStringRedisTemplate.opsForStream()
                    .add(StreamRecords.newRecord()
                            .in(TOKEN_STREAM_KEY)
                            .ofMap(Map.of("data", json)))
                    .doOnSuccess(id -> log.debug("토큰 사용량 발행 성공: txnId={}, userNo={}, totalTokens={}, streamId={}",
                            txid, userNo, totalTokens, id))
                    .doOnError(e -> log.error("토큰 사용량 발행 실패: txnId={}, errorMessage={}", txid, e.getMessage()))
                    .onErrorResume(e -> Mono.empty())
                    .then();
        } catch (JsonProcessingException e) {
            log.error("TokenUsageEvent 직렬화 실패: txnId={}, errorMessage={}", txid, e.getMessage());
            return Mono.empty();
        }
    }

    private String maskApiKey(String userApiKey) {
        if (userApiKey == null || userApiKey.length() < 8) {
            return "INVALID_KEY";
        }
        return userApiKey.substring(0, 8) + "-****-****-****";
    }
}
