package com.aigateway.controlplane.redis.repository;

import java.util.List;

import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.stereotype.Repository;

import com.aigateway.controlplane.config.RedisKeyProperties;
import com.aigateway.controlplane.domain.dto.ModelPerformanceStat;
import com.aigateway.controlplane.domain.entity.AiApiKeyDTO;
import com.aigateway.controlplane.domain.entity.AiModelDTO;
import com.aigateway.controlplane.domain.entity.AiServiceDTO;
import com.aigateway.controlplane.domain.entity.PromptDTO;
import com.aigateway.controlplane.domain.entity.PromptServiceMapDTO;
import com.aigateway.controlplane.domain.entity.UserAccessKeyDTO;
import com.aigateway.controlplane.domain.entity.UserAccessKeyScopeDTO;
import com.aigateway.controlplane.domain.entity.UserTokenContext;
import com.aigateway.controlplane.domain.entity.WebClientConfigDTO;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
@RequiredArgsConstructor
public class RedisRepository {

    private final ReactiveRedisTemplate<String, Object> reactiveRedisTemplate;
    private final RedisKeyProperties redisKeyProperties;
    private final RedisValueConverter converter;

    // 운영 안전용 (키가 많을 수 있으니 buffer로 끊어서 MGET)
    private static final int SCAN_COUNT_HINT = 1000;
    private static final int MGET_BATCH_SIZE = 500;

    // =========================
    // 공통 유틸
    // =========================

    /**
     * prefix 기반 전체 조회 (SCAN + 배치 multiGet)
     * prefix 예: "config:aiModel:" / "user:accessKey:"
     */
    private <T> Mono<List<T>> scanAndMultiGet(String prefix, Class<T> clazz) {
        String pattern = prefix + "*";

        ScanOptions options = ScanOptions.scanOptions()
                .match(pattern)
                .count(SCAN_COUNT_HINT)
                .build();

        return reactiveRedisTemplate.scan(options)
                .buffer(MGET_BATCH_SIZE)
                .concatMap(keysBatch ->
                        reactiveRedisTemplate.opsForValue()
                                .multiGet(keysBatch)
                                .flatMapMany(values -> Flux.fromIterable(values))
                )
                .filter(v -> v != null)
                .map(v -> converter.toObject(v, clazz))
                .collectList()
                .defaultIfEmpty(List.of());
    }

    /**
     * 단건 조회 (GET)
     * key 예: "user:accessKey:{uakId}"
     */
    private <T> Mono<T> getByKey(String key, Class<T> clazz) {
        return reactiveRedisTemplate.opsForValue()
                .get(key)
                .map(v -> converter.toObject(v, clazz));
    }

    // =========================
    // UserAccessKey
    // =========================

    public Mono<List<UserAccessKeyDTO>> findAllUserAccessKeys() {
        String prefix = redisKeyProperties.getUserAccessKey();
        return scanAndMultiGet(prefix, UserAccessKeyDTO.class);
    }

    public Mono<UserAccessKeyDTO> findUserAccessKeyById(String uakId) {
        String key = redisKeyProperties.getUserAccessKey() + uakId;
        return getByKey(key, UserAccessKeyDTO.class);
    }

    // =========================
    // UserAccessKeyScope
    // =========================

    public Mono<List<UserAccessKeyScopeDTO>> findAllUserAccessKeyScopes() {
        String prefix = redisKeyProperties.getUserAccessKeyScope();
        return scanAndMultiGet(prefix, UserAccessKeyScopeDTO.class);
    }

    public Mono<UserAccessKeyScopeDTO> findUserAccessKeyScopeById(String scopeId) {
        String key = redisKeyProperties.getUserAccessKeyScope() + scopeId;
        return getByKey(key, UserAccessKeyScopeDTO.class);
    }

    // =========================
    // AiModel
    // =========================

    public Mono<List<AiModelDTO>> findAllAiModels() {
        String prefix = redisKeyProperties.getAiModel();
        return scanAndMultiGet(prefix, AiModelDTO.class);
    }

    public Mono<AiModelDTO> findAiModelById(String modelId) {
        String key = redisKeyProperties.getAiModel() + modelId;
        return getByKey(key, AiModelDTO.class);
    }

    // =========================
    // AiService
    // =========================

    public Mono<List<AiServiceDTO>> findAllAiServices() {
        String prefix = redisKeyProperties.getAiService();
        return scanAndMultiGet(prefix, AiServiceDTO.class);
    }

    public Mono<AiServiceDTO> findAiServiceById(String serviceId) {
        String key = redisKeyProperties.getAiService() + serviceId;
        return getByKey(key, AiServiceDTO.class);
    }

    // =========================
    // AiApiKey
    // =========================

    public Mono<List<AiApiKeyDTO>> findAllAiApiKeys() {
        String prefix = redisKeyProperties.getAiApiKey();
        return scanAndMultiGet(prefix, AiApiKeyDTO.class);
    }

    public Mono<AiApiKeyDTO> findAiApiKeyById(String apiKeyId) {
        String key = redisKeyProperties.getAiApiKey() + apiKeyId;
        return getByKey(key, AiApiKeyDTO.class);
    }

    public Mono<List<PromptServiceMapDTO>> findAllPromptService() {
        String prefix = redisKeyProperties.getPromptService();
        return scanAndMultiGet(prefix, PromptServiceMapDTO.class);
    }

    public Mono<PromptServiceMapDTO> findPromptGlobalById(String id) {
        String key = redisKeyProperties.getPromptService() + id;
        return getByKey(key, PromptServiceMapDTO.class);
    }

    // =========================
    // Prompt
    // =========================

    public Mono<List<PromptDTO>> findAllPrompts() {
        String prefix = redisKeyProperties.getPrompt();
        return scanAndMultiGet(prefix, PromptDTO.class);
    }

    public Mono<PromptDTO> findPromptById(String promptId) {
        String key = redisKeyProperties.getPrompt() + promptId;
        return getByKey(key, PromptDTO.class);
    }

    // =========================
    // WebClientConfig
    // =========================

    public Mono<List<WebClientConfigDTO>> findAllWebClientConfig() {
        String prefix = redisKeyProperties.getWebClientConfig();
        return scanAndMultiGet(prefix, WebClientConfigDTO.class);
    }

    public Mono<WebClientConfigDTO> findWebClientConfigById(String id) {
        String key = redisKeyProperties.getWebClientConfig() + id;
        return getByKey(key, WebClientConfigDTO.class);
    }

    // =========================
    // ModelPerformanceStat
    // =========================

    public Mono<List<ModelPerformanceStat>> findAllModelPerformanceStats() {
        String prefix = redisKeyProperties.getModelStat();
        return scanAndMultiGet(prefix, ModelPerformanceStat.class);
    }

    // =========================
    // UserTokenBalance
    // =========================

    /**
     * 사용자 API Key로 TokenBalance 조회
     * Redis 키: user:tokenBalance:{userNo}
     */
    public Mono<UserTokenContext> findUserTokenBalance(String userNo) {
        String key = redisKeyProperties.getUserTokenBalance() + userNo;

        return reactiveRedisTemplate.opsForValue()
                .get(key)
                .map(v -> converter.toObject(v, UserTokenContext.class))
                .defaultIfEmpty(new UserTokenContext(/* 기본값 */));
    }
}

