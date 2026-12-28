package com.aigateway.controlplane.domain.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * WebClient 네트워크 설정 DTO
 * 모든 AI 서비스에 공통으로 적용됩니다.
 *
 * Redis 키:
 * - config:webclient:{webClientConfigId}
 *
 * 갱신 이벤트:
 * - 관리자가 설정 변경 시 CP → Redis 업데이트 및 Pub/Sub 발행 필요
 * - Channel: "config:refresh"
 * - Message: "CREATE:webclient:{webClientConfigId}" / "UPDATE:webclient:{webClientConfigId}" / "DELETE:webclient:{webClientConfigId}"
 *
 * 전역 설정 이유:
 * - AI 서비스들의 응답 속도가 비슷함 (모두 LLM)
 * - 서비스별 타임아웃 차별화 불필요
 * - 설정 관리 복잡도 감소
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebClientConfigDTO {

    private UUID webClientConfigId;

    // ========== 타임아웃 설정 (밀리초) ==========
    private Integer connectionTimeoutMs;
    private Integer responseTimeoutMs;
    private Integer readTimeoutMs;
    private Integer writeTimeoutMs;

    // ========== 메모리 설정 ==========
    private Integer maxMemorySizeBytes;

    // ========== 재시도 설정 ==========
    private Integer maxRetryAttempts;
    private Integer retryBackoffMs;

    // ========== 메타데이터 ==========
    private String configName;
    private Boolean isActive;
    private Boolean isDeleted;   // ← 추가

    // ========== 감사 필드 ==========
    private Instant createdAt;
    private Instant updatedAt;
}