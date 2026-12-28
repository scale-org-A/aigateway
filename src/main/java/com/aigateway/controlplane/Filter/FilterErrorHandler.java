package com.aigateway.controlplane.Filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.aigateway.controlplane.exception.ApiErrorResponse;
import com.aigateway.controlplane.exception.BaseErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Slf4j
public final class FilterErrorHandler {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    private FilterErrorHandler() {
    }

    public static Mono<Void> writeErrorResponse(
            ServerWebExchange exchange,
            BaseErrorCode errorCode
    ) {
        exchange.getAttributes().put("errorCode", errorCode.code());

        if (errorCode.httpStatus() >= 500) {
            log.error("[{}] {} - Path: {}",
                    errorCode.code(),
                    errorCode.logMessage(),
                    exchange.getRequest().getPath());
        } else {
            log.warn("[{}] {} - Path: {}",
                    errorCode.code(),
                    errorCode.logMessage(),
                    exchange.getRequest().getPath());
        }

        ApiErrorResponse response = new ApiErrorResponse(
                false,
                errorCode.code(),
                errorCode.clientMessage()
        );

        exchange.getResponse().setStatusCode(HttpStatus.valueOf(errorCode.httpStatus()));
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        exchange.getResponse().getHeaders().set("X-Error-Code", errorCode.code());

        try {
            byte[] bytes = objectMapper.writeValueAsBytes(response);
            DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
            return exchange.getResponse().writeWith(Mono.just(buffer));
        } catch (JsonProcessingException e) {
            log.error("Error serializing error response: {}", e.getMessage());
            return exchange.getResponse().setComplete();
        }
    }
}
