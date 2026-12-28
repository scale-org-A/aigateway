package com.aigateway.controlplane.domain.openai.assistant.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * OpenAI Assistants API - Thread 생성 요청 DTO
 * Thread는 Assistant와 사용자 간의 대화 세션을 나타냅니다.
 *
 * @see <a href="https://platform.openai.com/docs/api-reference/threads/createThread">Create Thread</a>
 * @see <a href="https://platform.openai.com/docs/assistants/how-it-works/creating-threads">Creating Threads Guide</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateThreadRequest {
    private List<ThreadMessage> messages;       // 초기 메시지 (선택사항)
    private Map<String, String> metadata;       // 사용자 정의 메타데이터

    /**
     * Thread 초기 메시지
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ThreadMessage {
        private String role;                    // "user" (assistant는 불가)
        private String content;                 // 메시지 내용
        private List<String> attachments;       // 첨부 파일 ID
        private Map<String, String> metadata;   // 메시지별 메타데이터
    }
}