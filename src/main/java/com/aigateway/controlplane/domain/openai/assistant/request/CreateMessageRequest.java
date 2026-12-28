package com.aigateway.controlplane.domain.openai.assistant.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * OpenAI Assistants API - Thread에 Message 추가 요청 DTO
 *
 * @see <a href="https://platform.openai.com/docs/api-reference/messages/createMessage">Create Message</a>
 * @see <a href="https://platform.openai.com/docs/assistants/how-it-works/creating-messages">Creating Messages Guide</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateMessageRequest {
    // 필수 필드
    private String role;                        // "user" 또는 "assistant"
    private String content;                     // 메시지 내용

    // 옵션 필드
    private List<Attachment> attachments;       // 첨부 파일
    private Map<String, String> metadata;       // 사용자 정의 메타데이터

    /**
     * 첨부 파일 정보
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Attachment {
        private String fileId;                  // 파일 ID
        private List<Tool> tools;               // 이 파일에 사용할 도구
    }

    /**
     * Tool 설정
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Tool {
        private String type;                    // "code_interpreter", "file_search"
    }
}