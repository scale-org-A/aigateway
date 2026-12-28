package com.aigateway.controlplane.config;

import com.aigateway.controlplane.client.LangchainClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties(IntegrationProperties.class)
public class IntegrationClientConfig {

    @Bean(name = "langchainWebClient")
    public WebClient langchainWebClient(IntegrationProperties props) {
        IntegrationProperties.Langchain lc = props.getLangchain();
        String baseUrl = lc.getBaseUrl() == null ? "" : lc.getBaseUrl().trim();
        long timeoutMs = Math.max(1, lc.getTimeoutSeconds()) * 1000L;
        WebClient.Builder builder = WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(
                        HttpClient.create().responseTimeout(Duration.ofMillis(timeoutMs))
                ))
                .codecs(c -> c.defaultCodecs().maxInMemorySize(Math.max(1, lc.getMaxInMemorySizeBytes())));
        if (!baseUrl.isBlank()) {
            builder.baseUrl(baseUrl);
        }
        return builder.build();
    }

    @Bean
    public LangchainClient langchainClient(
            @org.springframework.beans.factory.annotation.Qualifier("langchainWebClient") WebClient langchainWebClient,
            IntegrationProperties props
    ) {
        return new LangchainClient(langchainWebClient, props);
    }
}
