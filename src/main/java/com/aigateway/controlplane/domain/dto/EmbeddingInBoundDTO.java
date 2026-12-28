package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Embedding 요청 DTO (RAG → aigateway)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmbeddingInBoundDTO {

    private List<EmbeddingItem> inputs;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmbeddingItem {
        private String itemId;
        private String content;
    }

}
