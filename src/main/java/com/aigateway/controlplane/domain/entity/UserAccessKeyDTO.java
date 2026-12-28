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
 * 사용자 접근 키 Redis 저장용 DTO
 *
 * Redis 키:
 * - user:useraccesskey:{uakId}
 *
 * 데이터 변경 시 → Redis 업데이트 및 Pub/Sub 발행 필요
 * - Channel: "config:refresh"
 * - Message: "CREATE:useraccesskey:{uakId}" / "UPDATE:useraccesskey:{uakId}" / "DELETE:useraccesskey:{uakId}"
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAccessKeyDTO implements Serializable {

    private UUID uakId;

    /** FK: user_account.user_no */
    private UUID userNo;

    /** 키 이름 */
    private String keyName;

    /** 키 상태 (NORMAL, ERROR, EXPIRED 등) */
    private String keyStatus;

    /** 삭제 여부 */
    private Boolean isDeleted;

    /** DB 생성/수정 시간 */
    private Instant createdAt;
    private Instant updatedAt;

}
