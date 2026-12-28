package com.aigateway.controlplane.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Redis 키 Prefix 설정 관리
 * application.yml의 redis.key 하위 설정을 바인딩합니다.
 */
@Configuration
@ConfigurationProperties(prefix = "redis.key")
@Data
public class RedisKeyProperties {
    private String userAccount;
    private String userAccessKey;
    private String userAccessKeyScope;
    private String aiModel;
    private String aiService;
    private String aiApiKey;
    private String promptService;
    private String prompt;


    /**
     * User Token Balance Redis 키 Prefix
     * 예: "user:tokenBalance:"
     */
    private String userTokenBalance;

    /**
     * WebClient 글로벌 설정 Redis 키
     */
    private String webClientConfig;

    /**
     * 모델 성능 통계 Redis 키 Prefix
     * 예: "route:modelstat:"
     */
    private String modelStat;
}
