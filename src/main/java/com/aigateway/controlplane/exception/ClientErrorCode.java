package com.aigateway.controlplane.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 클라이언트 에러 코드 (4xx)
 * 클라이언트의 잘못된 요청으로 인한 에러
 */
@Getter
@AllArgsConstructor
public enum ClientErrorCode implements BaseErrorCode {

    // 400 Bad Request
    BAD_REQUEST(
            400,
            "CLIENT.BAD_REQUEST",
            "잘못된 요청입니다.",
            "AI service returned 400 Bad Request"
    ),

    UNSUPPORTED_AI_SERVICE(
            400,
            "CLIENT.UNSUPPORTED_AI_SERVICE",
            "지원하지 않는 AI 서비스입니다.",
            "Requested AI service is not supported"
    ),

    UNSUPPORTED_FILE_TYPE(
            400,
            "CLIENT.UNSUPPORTED_FILE_TYPE",
            "지원하지 않는 파일 형식입니다. (지원: jpg, png, pdf, xml)",
            "Unsupported file MIME type in parts"
    ),

    EMPTY_PROMPT(
            400,
            "CLIENT.EMPTY_PROMPT",
            "프롬프트가 비어있습니다.",
            "User Prompt is null or empty"
    ),

    // 401 Unauthorized
    MISSING_API_KEY(
            401,
            "CLIENT.MISSING_API_KEY",
            "API 키가 필요합니다.",
            "API key header not provided"
    ),

    INVALID_API_KEY(
            401,
            "CLIENT.INVALID_API_KEY",
            "유효하지 않은 유저 인증 키입니다.",
            "UserAccess key not found in Redis"
    ),

    // 402 Payment Required
    INSUFFICIENT_TOKEN(
            402,
            "CLIENT.INSUFFICIENT_TOKEN",
            "토큰이 부족합니다.",
            "Insufficient token "
    ),

    // 403 Forbidden
    SERVICE_ACCESS_DENIED(
            403,
            "CLIENT.SERVICE_ACCESS_DENIED",
            "해당 AI 서비스에 대한 접근 권한이 없습니다.",
            "User does not have permission to access requested AI service"
    ),

    // 404 Not Found
    AI_MODEL_NOT_FOUND(
            404,
            "CLIENT.AI_MODEL_NOT_FOUND",
            "요청한 AI 모델 또는 엔드포인트를 찾을 수 없습니다.",
            "AI service returned 404 - model or endpoint not found"
    ),

    // 429 Too Many Requests
    RATE_LIMITED(
            429,
            "CLIENT.RATE_LIMITED",
            "요청이 너무 많습니다. 잠시 후 다시 시도해주세요.",
            "Rate limit exceeded"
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
