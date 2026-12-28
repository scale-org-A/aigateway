package com.aigateway.controlplane.domain.openai.chat.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/**
 * OpenAI Chat Completions API 요청 DTO
 *
 * @see <a href="https://platform.openai.com/docs/api-reference/chat/create">Chat Completions API</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ChatCompletionRequest {
    // 필수 필드
    private String model;                       // "gpt-4", "gpt-3.5-turbo"
    private List<ChatMessage> messages;         // 대화 메시지

    // 옵션 필드
    private Double temperature;                 // 0.0 ~ 2.0 (default: 1.0)

    @JsonProperty("max_completion_tokens")
    private Integer maxCompletionTokens;               // 최대 토큰

    @JsonProperty("top_p")
    private Double topP;                        // 0.0 ~ 1.0

    private Integer n;                          // 생성 개수 (default: 1)
    private Boolean stream;                     // 스트리밍 여부
    private List<String> stop;                  // 중단 시퀀스

    @JsonProperty("stream_options")
    private StreamOptions streamOptions;

    private List<Tool> tools;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StreamOptions {
        @JsonProperty("include_usage")
        private Boolean includeUsage;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Tool {
        private String type;   // "web_search_preview"
    }
}