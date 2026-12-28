package com.aigateway.controlplane.domain.openai.assistant.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * OpenAI Assistants API - Message 응답 DTO
 * Thread 내의 메시지 객체로, 사용자나 Assistant가 작성한 내용을 포함합니다.
 *
 * @see <a href="https://platform.openai.com/docs/api-reference/messages/object">Message Object</a>
 * @see <a href="https://platform.openai.com/docs/assistants/how-it-works/message-annotations">Message Annotations</a>
 */
@Data
@NoArgsConstructor
public class MessageResponse {
    private String id;                          // "msg_abc123"
    private String object;                      // "thread.message"

    @JsonProperty("created_at")
    private Long createdAt;                     // Unix timestamp

    @JsonProperty("thread_id")
    private String threadId;                    // 속한 Thread ID

    private String status;                      // "in_progress", "incomplete", "completed"

    @JsonProperty("incomplete_details")
    private Object incompleteDetails;           // 불완전한 경우 상세 정보

    @JsonProperty("completed_at")
    private Long completedAt;                   // 완료 시간

    @JsonProperty("incomplete_at")
    private Long incompleteAt;                  // 불완전 시간

    private String role;                        // "user" 또는 "assistant"
    private List<Content> content;              // 메시지 내용

    @JsonProperty("assistant_id")
    private String assistantId;                 // Assistant ID (assistant 메시지만)

    @JsonProperty("run_id")
    private String runId;                       // Run ID (assistant 메시지만)

    private List<Attachment> attachments;       // 첨부 파일
    private Map<String, String> metadata;       // 사용자 정의 메타데이터

    /**
     * 메시지 내용
     */
    @Data
    @NoArgsConstructor
    public static class Content {
        private String type;                    // "text", "image_file", "image_url"
        private Text text;                      // type이 "text"일 때

        @JsonProperty("image_file")
        private ImageFile imageFile;            // type이 "image_file"일 때

        @JsonProperty("image_url")
        private ImageUrl imageUrl;              // type이 "image_url"일 때
    }

    /**
     * 텍스트 내용
     */
    @Data
    @NoArgsConstructor
    public static class Text {
        private String value;                   // 실제 텍스트
        private List<Annotation> annotations;   // 주석 (인용, 파일 등)
    }

    /**
     * 주석
     */
    @Data
    @NoArgsConstructor
    public static class Annotation {
        private String type;                    // "file_citation", "file_path"
        private String text;                    // 주석 텍스트

        @JsonProperty("file_citation")
        private FileCitation fileCitation;

        @JsonProperty("file_path")
        private FilePath filePath;

        @JsonProperty("start_index")
        private Integer startIndex;

        @JsonProperty("end_index")
        private Integer endIndex;
    }

    /**
     * 파일 인용
     */
    @Data
    @NoArgsConstructor
    public static class FileCitation {
        @JsonProperty("file_id")
        private String fileId;
        private String quote;
    }

    /**
     * 파일 경로
     */
    @Data
    @NoArgsConstructor
    public static class FilePath {
        @JsonProperty("file_id")
        private String fileId;
    }

    /**
     * 이미지 파일
     */
    @Data
    @NoArgsConstructor
    public static class ImageFile {
        @JsonProperty("file_id")
        private String fileId;
        private String detail;                  // "auto", "low", "high"
    }

    /**
     * 이미지 URL
     */
    @Data
    @NoArgsConstructor
    public static class ImageUrl {
        private String url;
        private String detail;                  // "auto", "low", "high"
    }

    /**
     * 첨부 파일
     */
    @Data
    @NoArgsConstructor
    public static class Attachment {
        @JsonProperty("file_id")
        private String fileId;
        private List<Tool> tools;
    }

    /**
     * Tool
     */
    @Data
    @NoArgsConstructor
    public static class Tool {
        private String type;                    // "code_interpreter", "file_search"
    }
}
