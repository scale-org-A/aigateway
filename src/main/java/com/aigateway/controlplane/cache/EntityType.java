package com.aigateway.controlplane.cache;

import java.util.Arrays;

/**
 * 캐시 엔티티 타입 정의
 */
public enum EntityType {
    AI_SERVICE("aiservice"),
    AI_MODEL("aimodel"),
    API_KEY("aiapikey"),
    USER_ACCESS_KEY("useraccesskey"),
    USER_ACCESS_KEY_SCOPE("useraccesskeyscope"),
    PROMPT("prompt"),
    PROMPT_SERVICE("promptservice"),

    WEB_CLIENT("webclientconfig");

    private final String value;

    EntityType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /**
     * 문자열에서 EntityType 변환
     *
     * @param value entity 문자열
     * @return EntityType
     * @throws IllegalArgumentException 알 수 없는 entity인 경우
     */
    public static EntityType from(String value) {
        return Arrays.stream(values())
                .filter(type -> type.value.equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("알 수 없는 entity 타입: " + value));
    }

    /**
     * 문자열이 유효한 EntityType인지 확인
     */
    public static boolean isValid(String value) {
        return Arrays.stream(values())
                .anyMatch(type -> type.value.equalsIgnoreCase(value));
    }
}