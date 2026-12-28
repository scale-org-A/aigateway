package com.aigateway.controlplane.redis.handler;

import org.springframework.stereotype.Service;

import com.aigateway.controlplane.cache.CacheService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * Redis Pub/Sub 메시지 처리 핸들러
 * <p>
 * 역할:
 * - 메시지 파싱 ("{method}:{entity}:{id}")
 * - entity별 라우팅 (적절한 캐시 서비스로 전달)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RedisMessageHandler {

    private final CacheService cacheService;

    /**
     * Pub/Sub 메시지 처리
     *
     * @param message 형식: "config:{CRUD_TYPE}:{entity}:{id}" 또는 "{CRUD_TYPE}:{entity}:{sub-entity}:{id}"
     *                예: "config:CREATE:useraccesskey:uuid-123"
     *                예: "config:CREATE:prompt:global:uuid-123"
     * @return 처리 결과 Mono
     */
    public Mono<Void> handle(String message) {
        // 전체 캐시 리로드
        if (message.contains("config:REBUILD_ALL")) {
            return cacheService.warmUp("Admin-Refresh");
        }

        // 모델 성능 통계 배치 갱신 (admin 1시간 주기)
        if (message.contains("config:REFRESH:modelstat")) {
            return cacheService.refreshModelStats();
        }

        // 메시지 파싱
        String[] parts = message.split(":");
        if (parts.length < 3) {
            log.warn("잘못된 메시지 형식: {}. 예상 형식: 'CRUD_TYPE:ENTITY:ID'", message);
            return Mono.empty();
        }

        String method = parts[1];
        String id = parts[parts.length - 1];

        // 중간 파트들을 entity로 조합 (예: "prompt:global")
        String entity = String.join(":", java.util.Arrays.copyOfRange(parts, 2, parts.length - 1));

        // entity별 라우팅 (CacheService 위임)
        return cacheService.handlePubSubMessage(method, entity, id)
                .onErrorResume(e -> {
                    log.error("캐시 갱신 실패: method={}, entity={}, id={}, error={}", method, entity, id, e.getMessage());
                    return Mono.empty();
                });
    }
}
