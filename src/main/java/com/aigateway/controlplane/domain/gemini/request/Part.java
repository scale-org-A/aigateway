package com.aigateway.controlplane.domain.gemini.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Gemini API - Part 객체
 * Content 내의 데이터 조각 (텍스트, 이미지, 함수 호출 등)
 *
 * @see <a href="https://ai.google.dev/api/rest/v1/Content#Part">Part Reference</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Part {
    // 다음 중 하나만 사용
    private String text;                        // 텍스트 내용

    @JsonProperty("inlineData")
    private Blob inlineData;                    // base64 인코딩된 미디어 (이미지, 오디오, 비디오)

    @JsonProperty("fileData")
    private FileData fileData;                  // 파일 URI 참조

    @JsonProperty("functionCall")
    private FunctionCall functionCall;          // 함수 호출 요청

    @JsonProperty("functionResponse")
    private FunctionResponse functionResponse;  // 함수 실행 결과

    /**
     * Blob - 인라인 미디어 데이터
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Blob {
        @JsonProperty("mimeType")
        private String mimeType;                // "image/jpeg", "audio/mp3" 등

        private String data;                    // base64 인코딩된 데이터
    }

    /**
     * FileData - 파일 참조
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FileData {
        @JsonProperty("mimeType")
        private String mimeType;

        @JsonProperty("fileUri")
        private String fileUri;                 // 파일 URI
    }

    /**
     * FunctionCall - 함수 호출
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FunctionCall {
        private String name;                    // 함수 이름
        private Object args;                    // 함수 인자 (JSON 객체)
    }

    /**
     * FunctionResponse - 함수 실행 결과
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FunctionResponse {
        private String name;                    // 함수 이름
        private Object response;                // 실행 결과 (JSON 객체)
    }
}
