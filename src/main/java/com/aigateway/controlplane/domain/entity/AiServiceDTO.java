package com.aigateway.controlplane.domain.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * AI 서비스 Redis 저장용 DTO
 *
 * Redis 키 :
 * - ai:aiservice:{serviceId}
 *
 * 데이터 변경 시 → Redis 업데이트 및 Pub/Sub 발행 필요
 * - Channel: "config:refresh"
 * - Message: "CREATE:aiservice:{serviceId}" / "UPDATE:aiservice:{serviceId}" / "DELETE:aiservice:{serviceId}"
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiServiceDTO implements Serializable {

    private UUID serviceId;

    /** 시스템용 서비스명 (openai, gemini, claude 등) */
    private String serviceName;

    /** 설명 */
    private String description;

    /** 활성화 여부 */
    private Boolean isActive;

    /** 삭제 여부 */
    private Boolean isDeleted;

    /** DB 생성/수정 시간 */
    private Instant createdAt;
    private Instant updatedAt;
}