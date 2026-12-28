package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * EMBEDDING 호출 ES 적재용 DTO
 * - 입력 토큰만 존재 (출력은 벡터라 적재 불가)
 * - responsePrompt 없음 (벡터값은 ES에 적재하지 않음)
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class EmbeddingPromptLogDTO extends BasePromptLogDTO {

    /** 입력 토큰 수 */
    private Integer inputTokens;

    /** 총 토큰 수 (임베딩은 input = total) */
    private Integer totalTokens;

    /** 배치 임베딩 아이템 수 */
    private Integer itemCount;
}
