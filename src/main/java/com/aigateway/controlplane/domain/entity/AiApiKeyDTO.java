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
 * AI API Key Redis 저장용 DTO
 *
 * Redis 키 :
 * - ai:apikey:{aiKeyId}
 *
 * 데이터 변경 시 → Redis 업데이트 및 Pub/Sub 발행 필요
 * - Channel: "config:refresh"
 * - Message: "CREATE:apikey:{aiKeyId}" / "UPDATE:apikey:{aiKeyId}" / "DELETE:apikey:{aiKeyId}"
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiApiKeyDTO implements Serializable {

    private UUID aiKeyId;

    /** FK: ai_service.service_id */
    private UUID serviceId;

    /** 이 키를 등록한 우리 시스템의 관리자 user_no */
    private UUID adminUserNo;

    /** 외부 AI 서비스 계정 이메일 (사용자가 직접 입력) */
    private String providerEmail;

    /** API 키 이름 */
    private String keyName;

    /** 암호화된 API 키 */
    private String encryptedKey;

    /** API 키 해시 */
    private String apiKeyHash;

    /** 키 상태 (NORMAL, ERROR, EXPIRED 등) */
    private String keyStatus;

    /** 활성화 여부 */
    private Boolean isActivated;

    /** 삭제 여부 */
    private Boolean isDeleted;

    /** DB 생성/수정 시간 */
    private Instant createdAt;
    private Instant updatedAt;
}
