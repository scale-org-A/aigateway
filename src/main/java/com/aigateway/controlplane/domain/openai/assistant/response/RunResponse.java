package com.aigateway.controlplane.domain.openai.assistant.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * OpenAI Assistants API - Run 응답 DTO
 * Assistant가 Thread의 메시지를 처리하는 실행 단위입니다.
 *
 * @see <a href="https://platform.openai.com/docs/api-reference/runs/object">Run Object</a>
 * @see <a href="https://platform.openai.com/docs/assistants/how-it-works/runs-and-run-steps">Runs and Run Steps Guide</a>
 * @see <a href="https://platform.openai.com/docs/assistants/tools/function-calling">Function Calling in Runs</a>
 */
@Data
@NoArgsConstructor
public class RunResponse {
    private String id;                          // "run_abc123"
    private String object;                      // "thread.run"

    @JsonProperty("created_at")
    private Long createdAt;                     // Unix timestamp

    @JsonProperty("thread_id")
    private String threadId;                    // Thread ID

    @JsonProperty("assistant_id")
    private String assistantId;                 // Assistant ID

    private String status;                      // "queued", "in_progress", "completed", "failed", "cancelled", etc.

    @JsonProperty("required_action")
    private RequiredAction requiredAction;      // 필요한 액션 (function calling 등)

    @JsonProperty("last_error")
    private LastError lastError;                // 마지막 에러

    @JsonProperty("expires_at")
    private Long expiresAt;                     // 만료 시간

    @JsonProperty("started_at")
    private Long startedAt;                     // 시작 시간

    @JsonProperty("cancelled_at")
    private Long cancelledAt;                   // 취소 시간

    @JsonProperty("failed_at")
    private Long failedAt;                      // 실패 시간

    @JsonProperty("completed_at")
    private Long completedAt;                   // 완료 시간

    @JsonProperty("incomplete_details")
    private Object incompleteDetails;           // 불완전 상세

    private String model;                       // 사용된 모델
    private String instructions;                // 사용된 지시사항

    private List<Tool> tools;                   // 사용된 도구

    private Map<String, String> metadata;       // 사용자 정의 메타데이터

    private Usage usage;                        // 토큰 사용량

    private Double temperature;                 // 온도 설정

    @JsonProperty("top_p")
    private Double topP;                        // Top P 설정

    @JsonProperty("max_prompt_tokens")
    private Integer maxPromptTokens;            // 최대 프롬프트 토큰

    @JsonProperty("max_completion_tokens")
    private Integer maxCompletionTokens;        // 최대 완성 토큰

    @JsonProperty("response_format")
    private Object responseFormat;              // 응답 포맷

    /**
     * 필요한 액션 (function calling)
     */
    @Data
    @NoArgsConstructor
    public static class RequiredAction {
        private String type;                    // "submit_tool_outputs"

        @JsonProperty("submit_tool_outputs")
        private SubmitToolOutputs submitToolOutputs;
    }

    /**
     * Tool 출력 제출
     */
    @Data
    @NoArgsConstructor
    public static class SubmitToolOutputs {
        @JsonProperty("tool_calls")
        private List<ToolCall> toolCalls;
    }

    /**
     * Tool 호출
     */
    @Data
    @NoArgsConstructor
    public static class ToolCall {
        private String id;                      // Tool call ID
        private String type;                    // "function"
        private Function function;
    }

    /**
     * Function 호출
     */
    @Data
    @NoArgsConstructor
    public static class Function {
        private String name;                    // 함수 이름
        private String arguments;               // 함수 인자 (JSON string)
    }

    /**
     * 마지막 에러
     */
    @Data
    @NoArgsConstructor
    public static class LastError {
        private String code;                    // "server_error", "rate_limit_exceeded", etc.
        private String message;                 // 에러 메시지
    }

    /**
     * Tool 정보
     */
    @Data
    @NoArgsConstructor
    public static class Tool {
        private String type;                    // "code_interpreter", "file_search", "function"
    }

    /**
     * 토큰 사용량
     */
    @Data
    @NoArgsConstructor
    public static class Usage {
        @JsonProperty("prompt_tokens")
        private Integer promptTokens;           // 입력 토큰

        @JsonProperty("completion_tokens")
        private Integer completionTokens;       // 출력 토큰

        @JsonProperty("total_tokens")
        private Integer totalTokens;            // 전체 토큰
    }
}
