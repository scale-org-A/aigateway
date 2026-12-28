package com.aigateway.controlplane.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ApiErrorResponse {
    private final boolean success;      // 항상 false
    private final String code;          // AUTH.ACCOUNT_LOCKED
    private final String message;       // 사용자 노출 문구(ko)
}
