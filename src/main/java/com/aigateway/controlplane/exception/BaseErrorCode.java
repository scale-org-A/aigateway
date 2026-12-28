package com.aigateway.controlplane.exception;

public interface BaseErrorCode {
    int httpStatus();
    String code();
    String clientMessage();
    String logMessage();
}
