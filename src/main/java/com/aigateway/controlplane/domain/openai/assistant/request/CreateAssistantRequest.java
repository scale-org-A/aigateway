package com.aigateway.controlplane.domain.openai.assistant.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * OpenAI Assistants API - Assistant 생성 요청 DTO
 * Assistant는 맞춤형 AI 모델로 특정 지시사항, 도구, 파일을 사용할 수 있습니다.
 *
 * @see <a href="https://platform.openai.com/docs/api-reference/assistants/createAssistant">Create Assistant</a>
 * @see <a href="https://platform.openai.com/docs/assistants/tools">Tools Overview</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateAssistantRequest {
    // 필수 필드
    private String model;                       // "gpt-4", "gpt-4-turbo", "gpt-4o"

    // 옵션 필드
    private String name;                        // Assistant 이름
    private String description;                 // Assistant 설명
    private String instructions;                // 시스템 프롬프트

    private List<Tool> tools;                   // 사용할 도구 (code_interpreter, file_search, function)

    @JsonProperty("tool_resources")
    private Map<String, Object> toolResources;  // 도구별 리소스 설정

    private Map<String, String> metadata;       // 사용자 정의 메타데이터

    private Double temperature;                 // 0.0 ~ 2.0

    @JsonProperty("top_p")
    private Double topP;                        // 0.0 ~ 1.0

    @JsonProperty("response_format")
    private Object responseFormat;              // 응답 포맷 (text, json_object 등)

    /**
     * Tool 설정
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Tool {
        private String type;                    // "code_interpreter", "file_search", "function"
        private Function function;              // type이 "function"일 때만 사용
    }

    /**
     * Function 설정
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Function {
        private String name;                    // 함수 이름
        private String description;             // 함수 설명
        private Map<String, Object> parameters; // JSON Schema
    }
}
