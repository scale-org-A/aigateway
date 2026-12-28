package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 로깅/메트릭용 Context
 * ELK 스택과 Prometheus 메트릭 수집에 사용됩니다.
 * 클라이언트에게 노출되지 않는 내부 정보를 포함합니다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoggingContext {

    // ========== 요청 정보 ==========

    /** 요청 추적 ID */
    private String requestId;

    /** 사용자 ID */
    private String userId;

    /** API Key 일부 (보안: "user-key-...abc") */
    private String apiKeyPrefix;

    /** 클라이언트 IP 주소 */
    private String ipAddress;

    // ========== Provider 정보 ==========

    /** AI 제공자: "openai", "gemini", "claude" */
    private String provider;

    /** 사용된 모델명 */
    private String model;

    /** 처리 상태: "success", "error" */
    private String status;

    // ========== 토큰/비용 ==========

    /** 입력 토큰 수 */
    private Integer inputTokens;

    /** 출력 토큰 수 */
    private Integer outputTokens;

    /** 요청 비용 (USD) */
    private Double cost;

    // ========== 세부 타이밍 ==========

    /** 검증 시간 (밀리초) */
    private Long validationTimeMs;

    /** 템플릿 조회 시간 (밀리초) */
    private Long templateLoadTimeMs;

    /** DTO 변환 시간 (밀리초) */
    private Long conversionTimeMs;

    /** Provider API 호출 시간 (밀리초) */
    private Long apiCallTimeMs;

    /** 전체 처리 시간 (밀리초) */
    private Long totalTimeMs;

    // ========== 에러 정보 ==========

    /** 에러 코드 */
    private String errorCode;

    /** 에러 타입 */
    private String errorType;

    /** 에러 메시지 */
    private String errorMessage;

    /** 스택 트레이스 (내부용) */
    private String stackTrace;

    // ========== 메타 ==========

    /** 타임스탬프 */
    private LocalDateTime timestamp;
}
