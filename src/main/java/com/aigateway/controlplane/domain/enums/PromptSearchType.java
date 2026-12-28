package com.aigateway.controlplane.domain.enums;

public enum PromptSearchType {
    ALL,        // 전체
    TAG,        // 태그
    NAME,       // 프롬프트명
    DESC,       // 설명
    CONTENT;    // 프롬프트 내용

    public static PromptSearchType from(String v) {
        if (v == null) return ALL;
        try {
            return PromptSearchType.valueOf(v.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ALL;
        }
    }
}
