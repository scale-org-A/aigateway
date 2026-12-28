package com.aigateway.controlplane.service;

import com.aigateway.controlplane.domain.dto.AiCallMetadataDTO;
import com.aigateway.controlplane.domain.dto.AiServiceConfig;
import com.aigateway.controlplane.domain.dto.ModelDetail;
import com.aigateway.controlplane.domain.dto.UserContext;

import java.util.UUID;

/**
 * 공통 오케스트레이션 셋업 결과
 * RequestOrchestrationService.buildContext()가 반환하며,
 * AIGatewayService의 각 처리 메서드(chat/embedding/image 등)가 주입받아 사용한다.
 */
public record OrchestrationContext(

        /* validation 결과 - 사용자 컨텍스트 (userNo, uakId, 토큰 잔액 등) */
        UserContext userContext,

        /* AI 서비스 스냅샷 (모델 목록, 키 목록, 프롬프트 등) */
        AiServiceConfig aiSnapshot,

        /* 복호화된 API 키 - 외부 AI API 호출에 사용 */
        String decryptedKey,

        /* API 키 ID - 블랙리스트 기록용 */
        UUID keyId,

        /* 암호화된 API 키 - ES 히스토리 로그 적재용 */
        String encryptedKey,

        /* 라우팅된 모델 정보 (code, maxResToken, modelId 등) */
        ModelDetail modelDetail,

        /* AI 호출 메타데이터 - 히스토리/토큰 추적용 */
        AiCallMetadataDTO metadata
) {}