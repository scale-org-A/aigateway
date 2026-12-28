package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Embedding 내부 응답 DTO (EmbeddingAiServiceAdapter → AIGatewayService)
 * - 외부 AI API 응답을 파싱한 결과
 * - history/token 처리 후 EmbeddingOutboundDTO로 변환되어 RAG에 반환
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmbeddingResponseDTO {

    private List<EmbeddingResult> results;

    /** 사용된 모델 */
    private String model;

    /** 입력 토큰 수 (Gemini는 null) */
    private Integer inputTokens;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmbeddingResult {
        private String itemId;
        private List<Float> embedding;
    }

}