package com.aigateway.controlplane.domain.gemini.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Google Gemini API - GenerateContent 요청 DTO
 *
 * @see <a href="https://ai.google.dev/api/rest/v1/models/generateContent">Generate Content API</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GenerateContentRequest {
    // 필수 필드
    private List<Content> contents;             // 대화 내용 (단일/멀티턴)

    // 옵션 필드
    @JsonProperty("generationConfig")
    private GenerationConfig generationConfig;  // 생성 설정

    @JsonProperty("safetySettings")
    private List<SafetySetting> safetySettings; // 안전 필터 설정

    @JsonProperty("systemInstruction")
    private Content systemInstruction;          // 시스템 프롬프트 (텍스트만)

    private List<Tool> tools;                   // 함수 호출 등 도구

    @JsonProperty("toolConfig")
    private ToolConfig toolConfig;              // 도구 설정

    @JsonProperty("cachedContent")
    private String cachedContent;               // 캐시된 콘텐츠 참조 (형식: cachedContents/{id})

    // ========== Inner Classes ==========

    /**
     * GenerationConfig - 모델 생성 및 출력 설정
     *
     * @see <a href="https://ai.google.dev/api/rest/v1/GenerationConfig">GenerationConfig Reference</a>
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class GenerationConfig {
        @JsonProperty("candidateCount")
        private Integer candidateCount;             // 생성할 응답 후보 개수 (기본: 1)

        @JsonProperty("stopSequences")
        private List<String> stopSequences;         // 중단 시퀀스 (최대 5개)

        @JsonProperty("maxOutputTokens")
        private Integer maxOutputTokens;            // 최대 출력 토큰

        private Double temperature;                 // 0.0 ~ 2.0 (기본: 1.0)

        @JsonProperty("topP")
        private Double topP;                        // 0.0 ~ 1.0

        @JsonProperty("topK")
        private Integer topK;                       // Top-K 샘플링

        @JsonProperty("responseMimeType")
        private String responseMimeType;            // "text/plain", "application/json"

        @JsonProperty("responseSchema")
        private Object responseSchema;              // JSON Schema (responseMimeType이 application/json일 때)

        @JsonProperty("presencePenalty")
        private Double presencePenalty;             // -2.0 ~ 2.0

        @JsonProperty("frequencyPenalty")
        private Double frequencyPenalty;            // -2.0 ~ 2.0

        @JsonProperty("thinkingConfig")
        private ThinkingConfig thinkingConfig;      // Thinking 모드 설정

        /**
         * ThinkingConfig - 사고(Thinking) 프로세스 설정
         */
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        @JsonInclude(JsonInclude.Include.NON_NULL)
        public static class ThinkingConfig {
            @JsonProperty("thinkingBudget")
            private Integer thinkingBudget;         // 0으로 설정하면 비활성화
        }
    }

    /**
     * SafetySetting - 안전 필터 설정 (각 카테고리별 최대 1개 설정)
     *
     * @see <a href="https://ai.google.dev/api/rest/v1/SafetySetting">SafetySetting Reference</a>
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SafetySetting {
        private HarmCategory category;              // 해로움 카테고리
        private HarmBlockThreshold threshold;       // 차단 임계값

        /**
         * 해로움 카테고리
         */
        public enum HarmCategory {
            HARM_CATEGORY_UNSPECIFIED,
            HARM_CATEGORY_HATE_SPEECH,              // 혐오 발언
            HARM_CATEGORY_SEXUALLY_EXPLICIT,        // 성적 콘텐츠
            HARM_CATEGORY_DANGEROUS_CONTENT,        // 위험한 콘텐츠
            HARM_CATEGORY_HARASSMENT,               // 괴롭힘
            HARM_CATEGORY_CIVIC_INTEGRITY           // 시민 무결성
        }

        /**
         * 차단 임계값
         */
        public enum HarmBlockThreshold {
            HARM_BLOCK_THRESHOLD_UNSPECIFIED,
            BLOCK_LOW_AND_ABOVE,                    // LOW 이상 차단
            BLOCK_MEDIUM_AND_ABOVE,                 // MEDIUM 이상 차단
            BLOCK_ONLY_HIGH,                        // HIGH만 차단
            BLOCK_NONE,                             // 차단하지 않음
            OFF                                     // 끄기
        }
    }

    /**
     * Tool - 함수 호출 및 코드 실행 도구
     *
     * @see <a href="https://ai.google.dev/api/rest/v1/Tool">Tool Reference</a>
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Tool {
        @JsonProperty("functionDeclarations")
        private List<FunctionDeclaration> functionDeclarations;

        @JsonProperty("codeExecution")
        private CodeExecution codeExecution;

        @JsonProperty("googleSearch")
        private GoogleSearch googleSearch;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        @JsonInclude(JsonInclude.Include.NON_NULL)
        public static class FunctionDeclaration {
            private String name;
            private String description;
            private Object parameters;
        }

        @Data
        @Builder
        @NoArgsConstructor
        @JsonInclude(JsonInclude.Include.NON_NULL)
        public static class CodeExecution {
        }

        /** Google Search grounding 활성화 - 빈 객체로 전달 */
        @Data
        @Builder
        @NoArgsConstructor
        @JsonInclude(JsonInclude.Include.NON_NULL)
        public static class GoogleSearch {
        }
    }

    /**
     * ToolConfig - 도구 사용 설정
     *
     * @see <a href="https://ai.google.dev/api/rest/v1/ToolConfig">ToolConfig Reference</a>
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ToolConfig {
        @JsonProperty("functionCallingConfig")
        private FunctionCallingConfig functionCallingConfig; // 함수 호출 설정

        /**
         * FunctionCallingConfig - 함수 호출 설정
         */
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        @JsonInclude(JsonInclude.Include.NON_NULL)
        public static class FunctionCallingConfig {
            private Mode mode;                      // 함수 호출 모드

            @JsonProperty("allowedFunctionNames")
            private List<String> allowedFunctionNames; // 허용된 함수 이름 (MODE가 ANY일 때)

            /**
             * 함수 호출 모드
             */
            public enum Mode {
                MODE_UNSPECIFIED,
                AUTO,                               // 모델이 자동 선택
                ANY,                                // 항상 함수 호출
                NONE                                // 함수 호출 안 함
            }
        }
    }
}
