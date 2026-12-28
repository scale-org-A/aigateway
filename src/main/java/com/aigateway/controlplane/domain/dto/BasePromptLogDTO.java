package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.OffsetDateTime;

/**
 * ES 적재용 로그 DTO 공통 부모 클래스
 *
 * 모든 AI 호출 타입(MULTIMODAL, EMBEDDING, IMAGE_GEN)이 공유하는 필드를 정의한다.
 * 타입별 DTO는 이 클래스를 상속하여 전용 필드만 추가한다.
 *
 * @SuperBuilder: Lombok 상속 환경에서 빌더 패턴을 지원하기 위해 @Builder 대신 사용
 *               부모/자식 모두 @SuperBuilder 선언 필요
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public abstract class BasePromptLogDTO {

    /** 비즈니스 트랜잭션 ID (AI 호출 1건 기준) */
    private String transactionId;

    /** 사용자 Access Key (UAK ID) */
    private String userAccessKey;

    /** AI 서비스명 (예: openai, gemini, claude 등) */
    private String serviceName;

    /** AI 서비스 ID */
    private String serviceId;

    /** 모델 ID */
    private String modelId;

    /** 모델 코드 (예: gpt-4.1-mini, claude-3-5-sonnet 등) */
    private String modelCode;

    /** 암호화된 AI API KEY */
    private String aiApiKey;

    /** 요청 시각 */
    private OffsetDateTime requestAt;

    /** 응답 시각 */
    private OffsetDateTime responseAt;

    /** 상태: SUCCESS / FAIL / CANCEL 등 */
    private String statusCode;

    /** 처리 지연(ms) = responseAt - requestAt */
    private Long latencyMs;

    /** 실패 시 에러 코드 (성공이면 null) */
    private String errorCode;

    /** 실패 시 오류메세지 (exceptionError) */
    private String errorMessage;

}
