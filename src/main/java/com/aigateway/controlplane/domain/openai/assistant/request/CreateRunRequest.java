package com.aigateway.controlplane.domain.openai.assistant.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * OpenAI Assistants API - Run 실행 요청 DTO
 * Thread에 있는 메시지들을 Assistant가 처리하도록 실행합니다.
 *
 * @see <a href="https://platform.openai.com/docs/api-reference/runs/createRun">Create Run</a>
 * @see <a href="https://platform.openai.com/docs/assistants/how-it-works/runs-and-run-steps">Runs and Run Steps Guide</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateRunRequest {
    // 필수 필드
    @JsonProperty("assistant_id")
    private String assistantId;                 // 사용할 Assistant ID

    // 옵션 필드 (Assistant 설정 오버라이드 가능)
    private String model;                       // 모델 오버라이드
    private String instructions;                // 시스템 프롬프트 오버라이드

    @JsonProperty("additional_instructions")
    private String additionalInstructions;      // 추가 지시사항

    private List<Tool> tools;                   // 도구 오버라이드

    private Map<String, String> metadata;       // 사용자 정의 메타데이터

    private Double temperature;                 // 0.0 ~ 2.0

    @JsonProperty("top_p")
    private Double topP;                        // 0.0 ~ 1.0

    @JsonProperty("max_prompt_tokens")
    private Integer maxPromptTokens;            // 최대 프롬프트 토큰

    @JsonProperty("max_completion_tokens")
    private Integer maxCompletionTokens;        // 최대 완성 토큰

    private Boolean stream;                     // 스트리밍 여부

    /**
     * Tool 설정
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Tool {
        private String type;                    // "code_interpreter", "file_search", "function"
    }
}
