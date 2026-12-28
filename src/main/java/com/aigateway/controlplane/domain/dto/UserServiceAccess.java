package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 유저의 개인별 사용 가능한 서비스 상세 정보 DTO
 *
 * 예시
 * {
 *  "serviceName" : "openai",
 *  "availablePrompts" : [ {"promptId": "123", "promptName": "Greetings", "content": "...", "processType": "pre"}, ... {} ]
 *  }
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserServiceAccess {
    /** 허용 서비스 id */
    private String serviceId;

    /** 허용되는 서비스 */
    private String serviceName;

    /** 유저의 사용가능한 프롬프트 정보 */
    private List<PromptDetail> availablePrompts;
}
