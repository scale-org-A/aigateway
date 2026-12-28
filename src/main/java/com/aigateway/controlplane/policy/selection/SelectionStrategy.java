package com.aigateway.controlplane.policy.selection;

import com.aigateway.controlplane.domain.dto.AiApiKeyDetail;

import java.util.List;

/**
 * 키 선택 전략 인터페이스 (Strategy Pattern)
 *
 * 구현체를 교체하여 다양한 선택 알고리즘 적용 가능:
 * - Round-Robin
 * - Weighted
 * - Least Recently Used
 * - Health-based
 *
 * ✅ Fix: 이 인터페이스는 변경하지 않음
 * 🔄 Variable: 구현체는 필요에 따라 추가/교체
 */
public interface SelectionStrategy {

    /**
     * 사용 가능한 키 목록에서 최적의 키를 선택
     *
     * @param availableKeys 사용 가능한 키 목록 (블랙리스트 제외된 상태)
     * @param serviceName AI 서비스명 (openai, claude, gemini 등)
     * @return 선택된 키
     */
    AiApiKeyDetail selectWithRR(List<AiApiKeyDetail> availableKeys, String serviceName);
}