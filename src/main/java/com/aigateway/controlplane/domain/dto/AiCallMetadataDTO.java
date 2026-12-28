package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
//필요없음
/**
 * AI 호출 이력 RDB 적재용 레디스 발행 DTO
 *
 * Redis Pub/Sub 이벤트
 * - Channel: "aigateway:history"
 * - Message: AiCallRecordDTO JSON
 *
 * 발행 시점:
 *   - AI 서비스 응답 이후 성공 여부와 상관없이 발행
 *
 * 구독 처리:
 * - CP에서 구독하여 히스토리 RDB 적재 필요
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiCallMetadataDTO {

    /** 비즈니스 트랜잭션 ID (AI 호출 1건 기준) */
    private String transactionId;

    /** 사용자 Access Key (UAK ID) */
    private String userAccessKey;

    /** AI 서비스 ID */
    private String serviceId;

    /** AI 서비스명 (예: openai, anthropic, vertex 등) */
    private String serviceName;

    /** 모델 코드 (예: gpt-4.1-mini, claude-3-5-sonnet 등) */
    private String modelCode;

    /** 모델 ID */
    private String modelId;

    /** 암호화 된 AI API KEY */
    private String aiApiKey;

    /** 입력 토큰 수 */
    private Integer inputTokens;

    /** 출력 토큰 수 */
    private Integer outputTokens;

    /** 요청 시각 */
    private OffsetDateTime requestTime;

    /** 응답 시각 */
    private OffsetDateTime responseTime;

    /** 상태: SUCCESS / FAIL / CANCEL / PENDING */
    private String statusCode;

    /** 총 토큰 수 (input + output) */
    private Integer totalTokens;

    /** 처리 지연(ms) = responseAt - requestAt */
    private Long latencyMs;

    /** 실패 시 에러 코드 (성공이면 null) */
    private String errorCode;

    /** 실패 시 에러메세지 */
    private String errorMessage;
}
