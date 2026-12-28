package com.aigateway.controlplane.domain.openai.assistant.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * OpenAI Assistants API - Assistant 응답 DTO
 * 생성된 Assistant의 구성 정보를 포함합니다.
 *
 * @see <a href="https://platform.openai.com/docs/api-reference/assistants/object">Assistant Object</a>
 * @see <a href="https://platform.openai.com/docs/assistants/overview">Assistants Overview</a>
 */
@Data
@NoArgsConstructor
public class AssistantResponse {
    private String id;                          // "asst_abc123"
    private String object;                      // "assistant"

    @JsonProperty("created_at")
    private Long createdAt;                     // Unix timestamp

    private String name;                        // Assistant 이름
    private String description;                 // Assistant 설명
    private String model;                       // 사용 모델
    private String instructions;                // 시스템 프롬프트

    private List<Tool> tools;                   // 활성화된 도구

    @JsonProperty("tool_resources")
    private Map<String, Object> toolResources;  // 도구 리소스

    private Map<String, String> metadata;       // 사용자 정의 메타데이터

    private Double temperature;                 // 온도 설정

    @JsonProperty("top_p")
    private Double topP;                        // Top P 설정

    @JsonProperty("response_format")
    private Object responseFormat;              // 응답 포맷

    /**
     * Tool 정보
     */
    @Data
    @NoArgsConstructor
    public static class Tool {
        private String type;                    // "code_interpreter", "file_search", "function"
        private Function function;              // type이 "function"일 때만
    }

    /**
     * Function 정보
     */
    @Data
    @NoArgsConstructor
    public static class Function {
        private String name;
        private String description;
        private Map<String, Object> parameters;
    }
}
