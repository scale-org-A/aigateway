package com.aigateway.controlplane.policy.selection;

import com.aigateway.controlplane.domain.dto.AiApiKeyDetail;
import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ServerErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Round-Robin 키 선택 전략
 *
 * 서비스별로 순차적으로 키를 선택하여 부하 분산
 *
 * 🔄 Variable: 나중에 다른 전략으로 교체 가능
 */
@Slf4j
@Component
public class RoundRobinStrategy implements SelectionStrategy {

    /**
     * 서비스별 Round-Robin 카운터
     * Key: serviceName (openai, claude, gemini 등)
     * Value: AtomicInteger (thread-safe 카운터)
     */
    private final Map<String, AtomicInteger> counters = new ConcurrentHashMap<>();

    @Override
    public AiApiKeyDetail selectWithRR(List<AiApiKeyDetail> availableKeys, String serviceName) {
        int size = availableKeys.size();
        if (size == 0) {
            throw new BizException(ServerErrorCode.AI_API_KEY_NOT_AVAILABLE);
        }
        //후보키가 1개면 카운터 증가 스킵
        if (size == 1) return availableKeys.get(0);

        // 1) serviceName별 카운터 가져오기 (없으면 생성)
        AtomicInteger counter = counters.computeIfAbsent(
                serviceName,
                k -> new AtomicInteger(0)
        );

        // 2) 인덱스 계산 (overflow 안전)
        int idx = Math.floorMod(counter.getAndIncrement(), size);

        // 3) 선택
        AiApiKeyDetail selected = availableKeys.get(idx);

        log.debug("RR 키 선택: service={}, idx={}, keyId={}",
                serviceName, idx, selected.getKeyId());

        return selected;
    }
}