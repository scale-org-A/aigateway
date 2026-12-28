package com.aigateway.controlplane.policy;

import com.aigateway.controlplane.exception.AiServiceErrorCode;
import com.aigateway.controlplane.exception.BaseErrorCode;
import org.springframework.stereotype.Component;

@Component
public class ErrorCodeMapper {

    public BaseErrorCode fromHttpStatus(int status) {

        return switch (status) {
            case 401, 403 -> AiServiceErrorCode.AUTH_FAILED;
            case 402 -> AiServiceErrorCode.INSUFFICIENT_QUOTA;
            case 404 -> AiServiceErrorCode.MODEL_NOT_FOUND;
            case 429 -> AiServiceErrorCode.RATE_LIMITED;
            case 503 -> AiServiceErrorCode.UNAVAILABLE;
            case 504 -> AiServiceErrorCode.TIMEOUT;
            default -> (status >= 400 && status < 500)
                    ? AiServiceErrorCode.BAD_REQUEST  // 4xx: 재시도 불가
                    : AiServiceErrorCode.ERROR;        // 5xx: 재시도 가능
        };
    }
}
