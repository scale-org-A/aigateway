package com.aigateway.controlplane.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 외부 AI 서비스 에러 코드
 * OpenAI, Claude, Gemini 등 외부 AI API 호출 시 발생하는 에러
 */
@Getter
@AllArgsConstructor
public enum AiServiceErrorCode implements BaseErrorCode {

    // 400 Bad Request - 잘못된 요청 (재시도 불가)
    BAD_REQUEST(
            400,
            "AI_SERVICE.BAD_REQUEST",
            "AI 서비스에 잘못된 요청을 보냈습니다.",
            "AI service returned 4xx - bad request"
    ),

    // 502 Bad Gateway - 외부 서비스 에러 응답
    ERROR(
            502,
            "AI_SERVICE.ERROR",
            "AI 서비스에서 오류가 발생했습니다.",
            "AI service returned error response"
    ),

    MODEL_NOT_FOUND(
            502,
            "AI_SERVICE.MODEL_NOT_FOUND",
            "AI 서비스에서 모델을 찾을 수 없습니다.",
            "AI service returned 404 - model not found"
    ),

    AUTH_FAILED(
            502,
            "AI_SERVICE.AUTH_FAILED",
            "AI 서비스 인증에 실패했습니다.",
            "AI service returned 401/403 - authentication failed"
    ),

    // 503 Service Unavailable
    RATE_LIMITED(
            503,
            "AI_SERVICE.RATE_LIMITED",
            "AI 서비스 요청 한도를 초과했습니다.",
            "AI service returned 429 - rate limit exceeded"
    ),

    INSUFFICIENT_QUOTA(
            503,
            "AI_SERVICE.INSUFFICIENT_QUOTA",
            "AI 서비스 잔액이 부족합니다.",
            "AI service returned 402 - insufficient quota"
    ),

    UNAVAILABLE(
            503,
            "AI_SERVICE.UNAVAILABLE",
            "AI 서비스를 일시적으로 사용할 수 없습니다.",
            "AI service is temporarily unavailable"
    ),

    // 504 Gateway Timeout
    TIMEOUT(
            504,
            "AI_SERVICE.TIMEOUT",
            "AI 서비스 응답 시간이 초과되었습니다.",
            "AI service request timeout"
    );

    private final int httpStatus;
    private final String code;
    private final String clientMessage;
    private final String logMessage;

    @Override
    public int httpStatus() {
        return httpStatus;
    }

    @Override
    public String code() {
        return code;
    }

    @Override
    public String clientMessage() {
        return clientMessage;
    }

    @Override
    public String logMessage() {
        return logMessage;
    }
}
