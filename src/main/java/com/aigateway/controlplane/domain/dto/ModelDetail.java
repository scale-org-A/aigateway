package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * AI 모델 상세 정보 DTO
 * Redis에 저장되는 모델 리스트 요소
 *
 * 예: {"name": "gpt-4o", "code": "gpt-4o", "maxResToken": 16000, "type": "chat"}
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelDetail implements Serializable {

    /** 모델 ID */
    private String modelId;

    /** 모델 표시 이름 (예: gpt-4o) */
    private String name;

    /** 실제 호출에 사용되는 모델 코드 */
    private String code;

    /** 최대 토큰 제한 */
    private long maxResToken;

    /** 가격 레벨 */
    private Integer priceLevel;

    /** 모델 타입 (chat / embedding 등) */
    private String type;
}
