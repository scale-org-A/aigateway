package com.aigateway.controlplane.cache;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Entity 업데이트 처리 핸들러 인터페이스
 *
 * @param <T> Entity DTO 타입
 */
public interface EntityUpdateHandler<T> {

    /**
     * Redis에서 entity 조회
     *
     * @param id entity ID (UUID 문자열)
     * @return Entity DTO
     */
    Mono<T> fetchById(String id);

    /**
     * State를 업데이트 (CREATE/UPDATE)
     *
     * @param old   기존 State
     * @param id    entity ID
     * @param dto   entity DTO
     * @return 업데이트된 새 State
     */
    CacheService.State updateState(CacheService.State old, UUID id, T dto);

    /**
     * State에서 entity 삭제
     *
     * @param old  기존 State
     * @param id   entity ID
     * @return 업데이트된 새 State
     */
    CacheService.State deleteFromState(CacheService.State old, UUID id);
}