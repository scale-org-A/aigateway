package com.aigateway.controlplane.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "integration")
public class IntegrationProperties {

    private Langchain langchain = new Langchain();

    @Data
    public static class Langchain {
        private String baseUrl = "";
        private long timeoutSeconds = 120;
        private int maxInMemorySizeBytes = 10 * 1024 * 1024;
    }
}
