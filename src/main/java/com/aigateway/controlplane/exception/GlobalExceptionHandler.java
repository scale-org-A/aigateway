package com.aigateway.controlplane.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 전역 예외 처리 핸들러
 *
 * Spring WebFlux Reactive 환경에서 발생하는 예외를 처리합니다.
 * BizException을 잡아서 적절한 HTTP 응답으로 변환합니다.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * BizException 처리
     * - ClientErrorCode, ServerErrorCode 등 모든 비즈니스 예외 처리
     */
    @ExceptionHandler(BizException.class)
    public Mono<ResponseEntity<ApiErrorResponse>> handleBizException(
            BizException e,
            ServerWebExchange exchange) {

        BaseErrorCode errorCode = e.getErrorCode();

        // 로깅 (클라이언트 에러는 WARN, 서버 에러는 ERROR)
        if (errorCode.httpStatus() >= 500) {
            log.error("[{}] {} - {}",
                errorCode.code(),
                errorCode.logMessage(),
                exchange.getRequest().getPath(),
                e);
        } else {
            log.warn("[{}] {} - {}",
                errorCode.code(),
                errorCode.logMessage(),
                exchange.getRequest().getPath());
        }

        // 응답 생성
        ApiErrorResponse response = new ApiErrorResponse(
                false,  // success = false
                errorCode.code(),
                errorCode.clientMessage()
        );

        return Mono.just(
                ResponseEntity
                        .status(errorCode.httpStatus())
                        .header("X-Error-Code", errorCode.code())  // AGW 메트릭용 헤더
                        .body(response)
        );
    }

    /**
     * 기타 예상치 못한 예외 처리
     */
    @ExceptionHandler(Exception.class)
    public Mono<ResponseEntity<ApiErrorResponse>> handleException(
            Exception e,
            ServerWebExchange exchange) {

        log.error("[UNEXPECTED_ERROR] Unexpected exception occurred - {}",
                exchange.getRequest().getPath(),
                e);

        ApiErrorResponse response = new ApiErrorResponse(
                false,
                "SERVER.INTERNAL_SERVER_ERROR",
                "서버 내부 오류가 발생했습니다."
        );

        return Mono.just(
                ResponseEntity
                        .status(500)
                        .header("X-Error-Code", "SERVER.INTERNAL_SERVER_ERROR")  // AGW 메트릭용 헤더
                        .body(response)
        );
    }
}