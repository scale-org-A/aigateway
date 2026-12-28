package com.aigateway.controlplane.exception;

import lombok.Getter;

/**
 * 비즈니스 예외 클래스
 *
 * BaseErrorCode를 구현한 모든 에러 코드(AuthErrorCode, SystemErrorCode 등)를
 * 받아서 RuntimeException으로 던질 수 있습니다.
 *
 * 사용 예시:
 * throw new BizException(AuthErrorCode.INVALID_API_KEY);
 * throw new BizException(SystemErrorCode.INTERNAL_SERVER_ERROR);
 */
@Getter
public class BizException extends RuntimeException {

    private final BaseErrorCode errorCode;

    /**
     * 에러 코드로 예외 생성
     * @param errorCode BaseErrorCode를 구현한 에러 코드 (서버에러 : ServerErrorCode, 클라이언트에러 : ClientErrorCode )
     */
    public BizException(BaseErrorCode errorCode) {
        super(errorCode.logMessage());
        this.errorCode = errorCode;
    }

    /**
     * 에러 코드와 추가 원인 예외로 생성 (체이닝)
     * @param errorCode BaseErrorCode를 구현한 에러 코드
     * @param cause 원인이 된 예외 (예: WebClientException, RedisException)
     */
    public BizException(BaseErrorCode errorCode, Throwable cause) {
        super(errorCode.logMessage(), cause);
        this.errorCode = errorCode;
    }
}
