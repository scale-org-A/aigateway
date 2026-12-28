package com.aigateway.controlplane.domain.openai.responses.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * OpenAI Responses API 요청 DTO
 *
 * @see <a href="https://platform.openai.com/docs/api-reference/responses">Responses API</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OpenAIResponsesRequest {

    public static final String TOOL_WEB_SEARCH = "web_search";
    public static final String PART_TEXT       = "input_text";
    public static final String PART_IMAGE      = "input_image";
    public static final String PART_FILE       = "input_file";
    public static final String ROLE_USER       = "user";

    private String model;

    private List<InputItem> input;

    private String instructions;        // 시스템 프롬프트

    @JsonProperty("max_output_tokens")
    private Integer maxOutputTokens;

    private Double temperature;

    private Boolean stream;

    private List<Tool> tools;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class InputItem {
        private String role;            // "user"
        private List<ContentPart> content;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ContentPart {
        private String type;            // "input_text" | "input_image" | "input_file"
        private String text;            // type=input_text
        @JsonProperty("image_url")
        private String imageUrl;        // type=input_image (data URL)
        @JsonProperty("file_data")
        private String fileData;        // type=input_file (data URL)
        private String filename;        // type=input_file
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Tool {
        private String type;            // "web_search_preview"
    }
}
