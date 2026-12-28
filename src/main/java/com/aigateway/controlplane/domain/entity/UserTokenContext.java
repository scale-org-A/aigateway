package com.aigateway.controlplane.domain.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Dynamic 유저 토큰 정보 DTO
 * 토큰 정보는 ttl 불필요
 *
 * Redis 키
 * - user:tokenBalance:{userNo}
 *
 * 저장 예시
 *      { "tokenBalance" : 1000000 }
 *
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserTokenContext {

    private long tokenBalance;
}
