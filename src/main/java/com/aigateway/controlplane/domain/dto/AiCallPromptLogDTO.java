package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * MULTIMODAL(chat) 호출 ES 적재용 DTO
 * - 입력/출력 토큰 모두 존재
 * - responsePrompt: 응답 텍스트 전문
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class AiCallPromptLogDTO extends BasePromptLogDTO {

    /** 응답 프롬프트 전문 */
    private String responsePrompt;

    /** 입력 토큰 수 */
    private Integer inputTokens;

    /** 출력 토큰 수 */
    private Integer outputTokens;

    /** 총 토큰 수 (input + output) */
    private Integer totalTokens;

    /** 요청 시스템 프롬프트  (모든 타입 공통) */
    private String requestSystemPrompt;

    /** 요청 유저 프롬프트  (모든 타입 공통) */
    private String requestUserPrompt;

}
