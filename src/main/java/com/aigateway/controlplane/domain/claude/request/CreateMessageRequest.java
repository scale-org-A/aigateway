package com.aigateway.controlplane.domain.claude.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Anthropic Claude Messages API - 메시지 생성 요청 DTO
 * Claude API는 stateless 방식으로, 매 요청마다 전체 대화 이력을 포함해야 합니다.
 *
 * @see <a href="https://docs.claude.com/en/api/messages">Messages API Reference</a>
 * @see <a href="https://docs.claude.com/claude/reference/messages-examples">Messages Examples</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties({"id", "name", "input", "toolUseId"})
public class CreateMessageRequest {
    // 필수 필드
    private String model;                       // "claude-sonnet-4-5-20250929", "claude-opus-4-20250514"
    private List<Message> messages;             // 대화 메시지 배열

    @JsonProperty("max_tokens")
    private Integer maxTokens;                  // 최대 생성 토큰 (필수!)

    // 선택 필드
    private Object system;                      // String 또는 SystemMessage[] - 시스템 프롬프트

    private Double temperature;                 // 0.0 ~ 1.0 (기본: 1.0)

    @JsonProperty("stop_sequences")
    private List<String> stopSequences;         // 중단 시퀀스

    private Boolean stream;                     // 스트리밍 여부

    private List<Tool> tools;                   // 사용 가능한 도구

    @JsonProperty("tool_choice")
    private ToolChoice toolChoice;              // 도구 사용 방식

    private ThinkingConfig thinking;            // 확장 사고 설정

    @JsonProperty("top_p")
    private Double topP;                        // 0.0 ~ 1.0

    @JsonProperty("top_k")
    private Integer topK;                       // Top-K 샘플링

    // ========== Inner Classes ==========

    /**
     * Message - 대화 메시지
     * role과 content 배열로 구성
     *
     * @see <a href="https://docs.claude.com/en/api/messages#messages">Message Structure</a>
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Message {
        private String role;                    // "user" 또는 "assistant"
        private List<Content> content;          // 콘텐츠 블록 배열
    }

    /**
     * Content - 메시지 콘텐츠 (다양한 타입)
     * TextContent, ImageContent, ToolUseContent, ToolResultContent 등
     *
     * @see <a href="https://docs.claude.com/claude/reference/messages-examples#vision">Vision Examples</a>
     * @see <a href="https://docs.claude.com/en/docs/agents-and-tools/tool-use">Tool Use Guide</a>
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Content {
        private String type;                    // "text", "image", "tool_use", "tool_result"

        // TextContent
        private String text;                    // type="text"일 때

        // ImageContent
        private ImageSource source;             // type="image"일 때

        // ToolUseContent (응답에서 받은 tool_use를 다시 보낼 때)
        private String id;                      // tool use ID
        private String name;                    // 도구 이름
        private Object input;                   // 도구 입력

        // ToolResultContent (도구 실행 결과)
        @JsonProperty("tool_use_id")
        private String toolUseId;               // 어떤 tool_use에 대한 결과인지
        // content 또는 content 배열 (재귀적으로 Content 포함 가능)

        /**
         * ImageSource - 이미지 소스
         */
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class ImageSource {
            private String type;                // "base64" 또는 "url"

            @JsonProperty("media_type")
            private String mediaType;           // "image/jpeg", "image/png", "image/gif", "image/webp"

            private String data;                // base64 인코딩된 이미지 (type="base64")
            private String url;                 // 이미지 URL (type="url")
        }
    }

    /**
     * Tool - 도구 정의
     *
     * @see <a href="https://docs.claude.com/en/docs/agents-and-tools/tool-use">Tool Use Documentation</a>
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Tool {
        private String name;                    // 도구 이름
        private String description;             // 도구 설명

        @JsonProperty("input_schema")
        private Object inputSchema;             // JSON Schema (도구 파라미터)
    }

    /**
     * ToolChoice - 도구 사용 방식 제어
     *
     * @see <a href="https://docs.claude.com/en/docs/agents-and-tools/tool-use#controlling-claudes-output">Controlling Tool Use</a>
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ToolChoice {
        private String type;                    // "auto", "any", "tool"
        private String name;                    // type="tool"일 때 특정 도구 이름
    }

    /**
     * ThinkingConfig - 확장 사고 설정
     * Claude가 응답 전에 추론 과정을 거치도록 함
     *
     * @see <a href="https://docs.claude.com/en/docs/build-with-claude/extended-thinking">Extended Thinking</a>
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ThinkingConfig {
        private String type;                    // "enabled" 또는 "disabled"

        @JsonProperty("budget_tokens")
        private Integer budgetTokens;           // 사고에 할당할 최대 토큰
    }

    /**
     * SystemMessage - 시스템 프롬프트 (배열 형태)
     * system 필드가 String이 아닌 객체 배열일 때 사용
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SystemMessage {
        private String type;                    // "text"
        private String text;                    // 시스템 프롬프트 내용

        @JsonProperty("cache_control")
        private CacheControl cacheControl;      // 프롬프트 캐싱 제어

        /**
         * CacheControl - 프롬프트 캐싱
         *87
         * @see <a href="https://docs.claude.com/en/docs/build-with-claude/prompt-caching">Prompt Caching</a>
         */
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class CacheControl {
            private String type;                // "ephemeral"
        }
    }
}
