package com.aigateway.controlplane.domain.openai.assistant.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * OpenAI Assistants API - Thread 응답 DTO
 * Thread는 Assistant와 사용자 간의 대화 세션을 나타냅니다.
 *
 * @see <a href="https://platform.openai.com/docs/api-reference/threads/object">Thread Object</a>
 * @see <a href="https://platform.openai.com/docs/assistants/overview">Assistants Overview</a>
 */
@Data
@NoArgsConstructor
public class ThreadResponse {
    private String id;                          // "thread_abc123"
    private String object;                      // "thread"

    @JsonProperty("created_at")
    private Long createdAt;                     // Unix timestamp

    private Map<String, String> metadata;       // 사용자 정의 메타데이터

    @JsonProperty("tool_resources")
    private Map<String, Object> toolResources;  // 도구 리소스
}
