package com.aigateway.controlplane.domain.dto;

import java.io.Serializable;

import com.aigateway.controlplane.enums.UserType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 글로벌 프롬프트 상세 정보 DTO
 * 서비스별 프롬프트 리스트 요소
 *
 * 예: {"promptId": "123", "promptName": "Greetings", "content": "...", "processType": "pre"}
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromptDetail implements Serializable {

    /** 프롬프트 식별자 */
    private String promptId;

    /** 프롬프트 이름 (관리 화면 표시용) */
    private String promptName;

    /** 프롬프트 내용 (실제 적용 템플릿) */
    private String content;

    /** 프롬프트 소유자 타입 (admin: 시스템 프롬프트, portal: 유저 프롬프트) */
    private UserType userType;
}
