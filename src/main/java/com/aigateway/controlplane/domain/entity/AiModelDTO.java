package com.aigateway.controlplane.domain.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * AI 모델 Redis 저장용 DTO
 *
 * Redis 키 :
 * - ai:aimodel:{modelId}
 *
 * 데이터 변경 시 → Redis 업데이트 및 Pub/Sub 발행 필요
 * - Channel: "config:refresh"
 * - Message: "CREATE:aimodel:{modelId}" / "UPDATE:aimodel:{modelId}" / "DELETE:aimodel:{modelId}"
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiModelDTO implements Serializable {

    private UUID modelId;

    /** FK: ai_service.service_id */
    private UUID serviceId;

    /** 모델 코드 (예: gpt-5, gpt-4.1-mini 등) */
    private String modelCode;

    /** 모델명 (UI 표기용) */
    private String modelName;

    /** 모델 타입(text, vision 등) */
    private String type;

    /** 모델 버전 (예: 5, 4.1) */
    private String version;

    /** 가격 레벨 */
    private Integer priceLevel;

    /** 최대 사용 가능 토큰 수 */
    private Long maxResToken;

    /** 요청 토큰 가격 ($/1M token) */
    private BigDecimal pricePerReqToken;

    /** 응답 토큰 가격 ($/1M token) */
    private BigDecimal pricePerResToken;

    /** 활성 여부 */
    private Boolean isActive;

    /** 삭제 여부 */
    private Boolean isDeleted;

    /** DB 생성/수정 시간 */
    private Instant createdAt;
    private Instant updatedAt;
}