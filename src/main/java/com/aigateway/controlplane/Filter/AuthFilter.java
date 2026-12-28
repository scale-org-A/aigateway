package com.aigateway.controlplane.Filter;

import com.aigateway.controlplane.exception.ClientErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AuthFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        if (FilterUtils.shouldSkipFilter(path)) {
            return chain.filter(exchange);
        }

        if (!path.startsWith("/api/ai")) {
            return chain.filter(exchange);
        }

        String apiKey = extractApiKey(exchange);

        if (!StringUtils.hasText(apiKey)) {
            return FilterErrorHandler.writeErrorResponse(exchange, ClientErrorCode.MISSING_API_KEY);
        }

        return chain.filter(exchange);
    }

    private String extractApiKey(ServerWebExchange exchange) {
        String headerKey = exchange.getRequest().getHeaders().getFirst("X-API-Key");
        if (StringUtils.hasText(headerKey)) {
            return headerKey;
        }
        String authorization = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7);
        }
        return exchange.getRequest().getQueryParams().getFirst("api_key");
    }
}
