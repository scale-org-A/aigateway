package com.aigateway.controlplane.domain.claude.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaudeTextRequest {

    public static final String TOOL_WEB_SEARCH_TYPE    = "web_search_20260318";
    public static final String TOOL_WEB_SEARCH_NAME    = "web_search";
    public static final String ALLOWED_CALLER_DIRECT   = "direct";

    private String model;

    private String system;

    private List<Message> messages;

    @JsonProperty("max_tokens")
    private Integer maxTokens;

    private Boolean stream;

    private List<Tool> tools;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Tool {
        private String type;
        private String name;
        @JsonProperty("max_uses")
        private Integer maxUses;
        @JsonProperty("allowed_callers")
        private List<String> allowedCallers;
    }

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Message {
        private String role; // "user"
        private List<Content> content;
    }

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Content {
        private String type;   // "text" | "image" | "document"
        private String text;   // for type="text"
        private Source source; // for type="image" | "document"

        @Data
        @Builder
        @JsonInclude(JsonInclude.Include.NON_NULL)
        public static class Source {
            private String type;                    // "base64" | "url"
            @JsonProperty("media_type")
            private String mediaType;               // for base64
            private String data;                    // for base64
            private String url;                     // for url type
        }
    }


}
