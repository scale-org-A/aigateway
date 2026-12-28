package com.aigateway.controlplane.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI Service 설정 Properties
 * application.yml의 ai.services 설정을 바인딩
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai.services")
public class AiServiceProperties {

    private OpenAI openai;
    private Gemini gemini;
    private Claude claude;

    @Data
    public static class WebSearch {
        private boolean enabled;
        private String betaHeader;
    }

    /**
     * OpenAI 설정
     */
    @Data
    public static class OpenAI {
        private String baseUrl;
        private String endpoint;
        private String embeddingEndpoint;
        private String authHeader;
        private String authPrefix;
        private WebSearch webSearch;

        public String getFullUrl() {
            return baseUrl + endpoint;
        }

        public String getEmbeddingUrl() {
            return baseUrl + embeddingEndpoint;
        }

        public boolean isWebSearchEnabled() {
            return webSearch != null && webSearch.isEnabled();
        }
    }

    /**
     * Gemini 설정
     */
    @Data
    public static class Gemini {
        private String baseUrl;
        private String endpointTemplate;
        private String embeddingEndpointTemplate;
        private String authType;
        private String authParamName;
        private WebSearch webSearch;

        public String getFullUrl(String model) {
            return baseUrl + endpointTemplate.replace("{model}", model);
        }

        public String getEmbeddingUrl(String model) {
            return baseUrl + embeddingEndpointTemplate.replace("{model}", model);
        }

        public boolean isWebSearchEnabled() {
            return webSearch != null && webSearch.isEnabled();
        }
    }

    /**
     * Claude (Anthropic) 설정
     */
    @Data
    public static class Claude {
        private String baseUrl;
        private String endpoint;
        private String authHeader;
        private String apiVersion;
        private String versionHeader;
        private WebSearch webSearch;

        public String getFullUrl() {
            return baseUrl + endpoint;
        }

        public boolean isWebSearchEnabled() {
            return webSearch != null && webSearch.isEnabled();
        }
    }
}
