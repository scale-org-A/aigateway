package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiApiKeyDetail {

    private UUID keyId;
    private String encryptedKey;
    private String keyStatus;
    private Integer priority;      // 우선순위
    private Integer weight;        // 로드 밸런싱 가중치
    private LocalDateTime lastUsedAt;  // 마지막 사용 시간
    private Boolean isBlackListed;
}
