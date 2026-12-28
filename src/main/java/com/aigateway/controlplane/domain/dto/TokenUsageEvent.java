package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 토큰 사용량 이벤트 용 DTO
 *
 * Redis Pub/Sub 이벤트
 * - Channel: "token:usage"
 * - Message: TokenUsageEvent JSON
 *
 * 발행 시점:
 * - AI 서비스 응답 스트리밍 완료 시
 * - 토큰 사용량 정보가 수집된 후 발행
 *
 * 구독 처리:
 * - CP에서 구독하여 토큰 잔액 차감 처리 필요
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TokenUsageEvent {
    /** 비즈니스 트랜잭션 ID (AI 호출 1건 기준) */
    private String transactionId;

    /** 사용자 번호 */
    private String userNo;

    /** 사용자 Access Key ID */
    private String uakId;

    /** AI 서비스 ID */
    private String serviceId;

    /** 모델 ID */
    private String modelId;

    /** AI 서비스명 (예: openai, anthropic) */
    private String serviceName;

    /** 사용된 모델명 (예: gpt-4o, claude-3-opus) */
    private String modelCode;

    /** 요청에 사용된 토큰 (inputTokens + cachedTokens) - 자동 계산됨 */
    private Integer inputTokens;

    /** 출력 토큰 수 */
    private Integer outputTokens;

    /** 총 토큰 수 (inputTokens + outputTokens + cachedTokens) */
    private Integer totalTokens;

    /** 이벤트 발생 시각 */
    private LocalDateTime timestamp;

}
