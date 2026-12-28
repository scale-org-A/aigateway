package com.aigateway.controlplane.domain.enums;

public enum ApiKeyTestResultStatus {
    VALID,      // 유효
    INVALID,    // 무효
    UNKNOWN     // 판단 불가 (쿼터/네트워크 등)
}
