package com.aigateway.controlplane.domain.gemini.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Gemini Embed Content API 요청 DTO
 * POST https://generativelanguage.googleapis.com/v1beta/models/{model}:embedContent
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmbedContentRequest {

    /** 임베딩할 텍스트 (List<String> join → 단일 Content) */
    private Content content;

    /** 임베딩 태스크 타입 (optional, 예: RETRIEVAL_DOCUMENT / RETRIEVAL_QUERY) */
    private String taskType;

    /** 임베딩 모델 */
    private String model;

}
