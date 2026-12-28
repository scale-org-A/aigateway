package com.aigateway.controlplane.service;

import com.aigateway.controlplane.domain.dto.AiApiKeyDetail;
import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ServerErrorCode;
import com.aigateway.controlplane.policy.selection.SelectionStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * 키 선택 서비스
 *
 * 책임:
 * - 여러 API 키 중 최적의 키 선택
 * - 성공/실패 기록 관리
 * - 헬스 체크 기반 필터링
 *
 * ✅ Fix: 이 서비스의 인터페이스는 변경하지 않음
 * 🔄 Variable: SelectionStrategy 구현체 교체 가능
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KeySelectionService {

    private final SelectionStrategy selectionStrategy;
    private final KeyHealthTracker healthTracker;

    /**
     * 여러 키 중 최적의 키 선택
     *
     * @param availableKeys 사용 가능한 키 목록
     * @param serviceName AI 서비스명
     * @return 선택된 키
     */
    public Mono<AiApiKeyDetail> selectKey(List<AiApiKeyDetail> availableKeys, String serviceName) {
        return Mono.fromCallable(() -> {
            log.debug("키 선택 요청: service={}, total={}", serviceName, availableKeys.size());

            // 1) 동적 헬스(블랙리스트) 기준으로 후보 필터링
            List<AiApiKeyDetail> healthyKeys = availableKeys.stream()
                    .filter(k -> !healthTracker.isBlacklisted(k.getKeyId()))
                    .toList();

            // 2) 후보가 없으면 예외
            if (healthyKeys.isEmpty()) {
                throw new BizException(ServerErrorCode.AI_API_KEY_NOT_AVAILABLE);
            }

            // 3) 알고리즘 선택
            AiApiKeyDetail selected = selectionStrategy.selectWithRR(healthyKeys, serviceName);

            // 4) 반환
            log.info("키 선택 완료: service={}, selectedKeyId={}, healthy={}",
                    serviceName, selected.getKeyId(), healthyKeys.size());

            return selected;
        });
    }

    /**
     * 키 사용 성공 기록
     *
     * @param keyId 성공한 키 ID
     */
    public void recordSuccessSync(UUID keyId) {
        healthTracker.recordSuccess(keyId);
    }

    /**
     * 키 사용 실패 기록
     *
     * @param keyId 실패한 키 ID
     * @param error 발생한 에러
     */
    public void recordFailureSync(UUID keyId, Throwable error) {
        healthTracker.recordFailure(keyId, error);
    }
}
