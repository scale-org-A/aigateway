package com.aigateway.controlplane.domain.enums;

public enum ModelType {
    // MultiModal로 커버 되지만 당분간 유지
    TEXT,

    // Embedding 전용
    EMBEDDING,

    // 이미지 생성 전용
    IMAGE_GENE,

    // 멀티모달 ( text, file, image )
    MULTIMODAL
}
