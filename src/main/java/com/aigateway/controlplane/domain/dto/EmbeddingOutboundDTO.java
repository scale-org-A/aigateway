package com.aigateway.controlplane.domain.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Embedding 외부 응답 DTO (AIGatewayService → RAG)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmbeddingOutboundDTO {

    private List<EmbeddingResult> results;

    /** 사용된 모델 - 내부 메트릭/로그용, RAG에 직렬화 안 됨 */
    @JsonIgnore
    private String model;

    /** 입력 토큰 수 - 내부 메트릭용, RAG에 직렬화 안 됨 (Gemini는 null) */
    @JsonIgnore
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
