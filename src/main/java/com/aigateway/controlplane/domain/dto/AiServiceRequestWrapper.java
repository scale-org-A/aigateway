package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 서비스 요청 래퍼 DTO
 * ConverterService에서 요청 변환 시 서비스명, 모델명과 함께 반환
 *
 * 목적:
 * - ConverterService가 선택한 모델 정보를 AiServiceAdapter에 전달
 *
 * 사용 흐름:
 * ConverterService.convertToAiServiceRequest()
 *   -> 모델 선택 (available_models 중 첫 번째)
 *   -> Provider별 Request DTO 생성
 *   -> AiServiceRequestWrapper로 래핑하여 반환
 *   -> AiServiceAdapter.callAiServiceApi()에서 사용
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiServiceRequestWrapper {
    /** AI 서비스명 ("openai", "gemini", "claude") */
    private String serviceName;

    /** 선택된 모델명 (예: "gpt-4", "gemini-pro", "claude-3-sonnet") */
    private String model;

    /** AI 서비스별 요청 DTO (ChatCompletionRequest | GenerateContentRequest | CreateMessageRequest) */
    private Object requestDTO;
}
