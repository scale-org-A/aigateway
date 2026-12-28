package com.aigateway.controlplane.domain.dto;

import com.aigateway.controlplane.domain.entity.AiApiKeyDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.UUID;

/**
 * AI 서비스 종합 스냅샷 클래스
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiServiceConfig implements Serializable {

    private String serviceName;

    private UUID serviceId;

    /** 사용 가능한 AI API KEY 리스트 */
    private List<AiApiKeyDetail> availableAiApiKeys;

    /** 사용 가능한 모델 리스트 */
    private List<ModelDetail> availableModels;

    /** 사용 가능한 글로벌 프롬프트 리스트 */
    private List<PromptDetail> availablePrompts;
}
