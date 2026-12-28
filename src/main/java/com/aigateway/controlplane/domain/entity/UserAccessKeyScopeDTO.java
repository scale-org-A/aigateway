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
 * 사용자 접근 키 범위 Redis 저장용 DTO
 *
 * Redis 키:
 * - user:accesskeyscope:{accessId}
 *
 * 데이터 변경 시 → Redis 업데이트 및 Pub/Sub 발행 필요
 * - Channel: "config:refresh"
 * - Message: "CREATE:useraccesskeyscope:{accessId}" / "UPDATE:useraccesskeyscope:{accessId}" / "DELETE:useraccesskeyscope:{accessId}"
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAccessKeyScopeDTO implements Serializable {

    private UUID accessId;

    /** FK: user_access_key.user_no */
    private UUID userNo;

    /** FK: ai_service.service_id */
    private UUID serviceId;

    /** 삭제 여부 */
    private Boolean isDeleted;

    /** 생성/수정 시각 */
    private Instant createdAt;
    private Instant updatedAt;
}