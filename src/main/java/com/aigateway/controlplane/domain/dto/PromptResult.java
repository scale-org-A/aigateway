package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromptResult {

    // AI 호출용 - userPre + content + userPost
    private String fullUserPrompt;

    // 시스템 프롬프트 - globalPre + globalPost
    private String fullSystemPrompt;

    // ES 적재용 시스템 프롬프트 (isPublic 필터링)
    private String loggableSystemPrompt;

    // ES 적재용 유저 프롬프트 (isPublic 필터링)
    private String loggableUserPrompt;
}
