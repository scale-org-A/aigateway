package com.aigateway.controlplane.domain.openai.embedding.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * OpenAI Embeddings API 요청 DTO
 * POST https://api.openai.com/v1/embeddings
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmbeddingRequest {

    /** 사용할 모델 (예: text-embedding-3-small) */
    private String model;

    /** 임베딩할 텍스트 목록 */
    private List<String> input;

    /** 벡터 인코딩 포맷 (float / base64) */
    @JsonProperty("encoding_format")
    private String encodingFormat;

}