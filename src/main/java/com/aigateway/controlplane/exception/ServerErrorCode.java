package com.aigateway.controlplane.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 서버 에러 코드 (5xx)
 * 서버 내부 문제 및 외부 서비스 연동 에러
 */
@Getter
@AllArgsConstructor
public enum ServerErrorCode implements BaseErrorCode {

    // 500 Internal Server Error - 서버 내부 에러
    AI_SERVICE_CONFIG_NOT_FOUND(
            500,
            "SERVER.AI_SERVICE_CONFIG_NOT_FOUND",
            "AI 서비스 설정을 찾을 수 없습니다.",
            "AI Service configuration not found in cache"
    ),

    RESPONSE_CONVERSION_ERROR(
            500,
            "SERVER.RESPONSE_CONVERSION_ERROR",
            "응답 변환 중 오류가 발생했습니다.",
            "Failed to convert AI service response to ChunkDTO"
    ),

    INTERNAL_SERVER_ERROR(
            500,
            "SERVER.INTERNAL_SERVER_ERROR",
            "서버 내부 오류가 발생했습니다.",
            "Internal server error occurred"
    ),

    NO_AVAILABLE_MODELS(
            500,
            "SERVER.NO_AVAILABLE_MODELS",
            "사용 가능한 AI 모델이 없습니다.",
            "No available models configured for AI service"

    ),

    TOKEN_UPDATE_FAILED(
            500,
            "SERVER.TOKEN_UPDATE_FAILED",
            "토큰 사용량 업데이트에 실패했습니다.",
            "Failed to update user token usage in Redis"
    ),

    PROMPT_APPLICATION_ERROR(
            500,
            "SERVER.PROMPT_APPLICATION_ERROR",
            "프롬프트 적용 중 오류가 발생했습니다.",
            "Failed to apply prompt templates to user content"
    ),

    API_KEY_DECRYPT_FAIL(
            500,
            "SERVER.API_KEY_DECRYPT_FAIL",
            "API Key 복호화에 실패했습니다.",
            "Failed to decrypt API key"
    ),

    USER_TOKEN_NOT_FOUND(
            500,
            "SERVER.USER_TOKEN_NOT_FOUND",
            "유저 토큰 정보가 존재하지 않습니다.",
            "User token context not found"
    ),

    REDIS_CONNECTION_ERROR(
            500,
            "SERVER.REDIS_CONNECTION_ERROR",
            "Redis 서버와의 연결에 실패했습니다.",
            "Failed to connect to Redis"
    ),

    // 503 Service Unavailable - API 키 관련
    AI_API_KEY_NOT_AVAILABLE(
            503,
            "SERVER.AI_API_KEY_NOT_AVAILABLE",
            "AI 서비스 키를 사용할 수 없습니다.",
            "AI API key is not available"
    ),

    LANGCHAIN_CONTEXT_ERROR(
            502,
            "SERVER.LANGCHAIN_CONTEXT_ERROR",
            "대화 컨텍스트 조회에 실패했습니다.",
            "Failed to fetch conversation context from LangChain"
    ),

    LANGCHAIN_TURN_APPEND_ERROR(
            502,
            "SERVER.LANGCHAIN_TURN_APPEND_ERROR",
            "대화 히스토리 저장에 실패했습니다.",
            "Failed to append conversation turn via LangChain"
    ),

    RAG_CITATION_SAVE_ERROR(
            502,
            "SERVER.RAG_CITATION_SAVE_ERROR",
            "citation 저장에 실패했습니다.",
            "Failed to save QA citations to RAG storage"
    ),

    QA_ORCHESTRATION_ERROR(
            500,
            "SERVER.QA_ORCHESTRATION_ERROR",
            "QA 처리 중 오류가 발생했습니다.",
            "QA orchestration failed"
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