package com.aigateway.controlplane.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 키 헬스 상태 추적기
 *
 * 역할:
 * - 키별 실패 이력 기록
 * - 블랙리스트 관리 (실패한 키 일시 제외)
 * - 자동 복구 (시간 경과 후)
 *
 * POC: 간단한 블랙리스트 방식
 * Production: Circuit Breaker 라이브러리로 교체 예정
 */
@Slf4j
@Component
public class KeyHealthTracker {

    /**
     * 키별 마지막 실패 시간
     * Key: keyId, Value: 실패 발생 시간
     */
    private final Map<UUID, LocalDateTime> lastFailureTime = new ConcurrentHashMap<>();

    /**
     * 블랙리스트 복구 대기 시간 (초)
     */
    private static final long BLACKLIST_RECOVERY_SECONDS = 5;

    /**
     * 키 사용 성공 기록
     * 블랙리스트에서 즉시 제거
     *
     * @param keyId 성공한 키 ID
     */
    public void recordSuccess(UUID keyId) {
        lastFailureTime.remove(keyId);
        log.debug("키 사용 성공 → 블랙리스트 해제: keyId={}", keyId);
    }

    /**
     * 키 사용 실패 기록
     * 블랙리스트에 추가
     *
     * @param keyId 실패한 키 ID
     * @param error 발생한 에러
     */
    public void recordFailure(UUID keyId, Throwable error) {
        lastFailureTime.put(keyId, LocalDateTime.now());
        log.warn("키 사용 실패 → 블랙리스트 추가: keyId={}, error={}",
                 keyId, error.getMessage());
    }

    /**
     * 키가 블랙리스트에 있는지 확인
     *
     * - 시간 경과했으면 자동 복구 (제거)
     * - 시간 안 지났으면 블랙리스트 유지
     *
     * @param keyId 확인할 키 ID
     * @return true: 블랙리스트 (사용 불가), false: 사용 가능
     */
    public boolean isBlacklisted(UUID keyId) {
        LocalDateTime failedAt = lastFailureTime.get(keyId);

        // 실패 이력 없음 → 정상
        if (failedAt == null) {
            return false;
        }

        // 경과 시간 확인
        long elapsedSeconds = Duration.between(failedAt, LocalDateTime.now()).getSeconds();

        // 복구 시간 경과 → 블랙리스트 해제
        if (elapsedSeconds >= BLACKLIST_RECOVERY_SECONDS) {
            lastFailureTime.remove(keyId);
            log.info("블랙리스트 자동 복구: keyId={}, elapsed={}초", keyId, elapsedSeconds);
            return false;
        }

        // 아직 복구 안 됨 → 블랙리스트 유지
        long remainingSeconds = BLACKLIST_RECOVERY_SECONDS - elapsedSeconds;
        log.debug("블랙리스트 유지: keyId={}, remaining={}초", keyId, remainingSeconds);
        return true;
    }

}
