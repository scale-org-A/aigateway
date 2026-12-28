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
 * 프롬프트 글로벌 매핑 Redis 저장용 DTO
 *
 * Redis 키 :
 * - prompt:global:{mapperId}
 *
 * 데이터 변경 시 → Redis 업데이트 및 Pub/Sub 발행 필요
 * - Channel: "config:refresh"
 * - Message: "CREATE:prompt:global:{mapperId}" / "UPDATE:prompt:global:{mapperId}" / "DELETE:prompt:global:{mapperId}"
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromptServiceMapDTO implements Serializable {
    /** PK: mapper_id */
    private UUID id;
    /** FK: prompt.prompt_id */
    private UUID promptId;
    /** FK aiService.service_id */
    private UUID serviceId;
    /** 삭제 여부 */
    private Boolean isDeleted;

    /** DB 생성/수정 시간 */
    private Instant createdAt;
    private Instant updatedAt;
}
