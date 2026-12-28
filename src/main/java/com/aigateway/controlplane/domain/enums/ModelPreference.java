package com.aigateway.controlplane.domain.enums;

/**
 * modelCode 미지정 시 AIG 모델 선택 힌트.
 * <ul>
 *   <li>{@code null}/미지정 — 기존 라우팅 유지
 *       ({@code route}: 속도+비용, 서비스 지정: priceLevel 최저)</li>
 *   <li>{@code CHEAP} — priceLevel 최저 (Graph RAG 등)</li>
 *   <li>{@code PREMIUM} — priceLevel 최고</li>
 * </ul>
 */
public enum ModelPreference {
    CHEAP,
    PREMIUM;

    /**
     * @return 파싱된 preference, blank/미지원 값이면 {@code null}(기존 라우팅)
     */
    public static ModelPreference from(String v) {
        if (v == null || v.isBlank()) {
            return null;
        }
        try {
            return ModelPreference.valueOf(v.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
