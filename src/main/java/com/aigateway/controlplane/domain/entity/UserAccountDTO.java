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
 * 사용자 계정 Redis 저장용 DTO
 *
 * Redis 키 :
 * - user:useraccount:{userNo}
 *
 * 데이터 변경 시 → Redis 업데이트 및 Pub/Sub 발행 필요
 * - Channel: "config:refresh"
 * - Message: "CREATE:useraccount:{userNo}" / "UPDATE:useraccount:{userNo}" / "DELETE:useraccount:{userNo}"
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAccountDTO implements Serializable {

    private UUID userNo;

    /** 사용자 ID (로그인용) */
    private String userId;

    /** 사용자 이름 */
    private String username;

    /** 이메일 */
    private String email;

    /** 전화번호 */
    private String phone;

    /** 활성화 여부 */
    private Boolean isActive;

    /** 잠김 여부 */
    private Boolean isLocked;

    /** 삭제 여부 */
    private Boolean isDeleted;

    /** 생성/수정 시각 */
    private Instant createdAt;
    private Instant updatedAt;

}