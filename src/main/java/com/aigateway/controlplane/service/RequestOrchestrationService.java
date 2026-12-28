package com.aigateway.controlplane.service;

import com.aigateway.controlplane.cache.SnapshotService;
import com.aigateway.controlplane.domain.dto.AiServiceConfig;
import com.aigateway.controlplane.domain.dto.ModelDetail;
import com.aigateway.controlplane.domain.dto.UserConfig;
import com.aigateway.controlplane.domain.enums.ModelPreference;
import com.aigateway.controlplane.domain.enums.ModelType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * 공통 오케스트레이션 셋업 서비스
 * <p>
 * chat / embedding / image / file 등 모든 타입의 AI 요청에서
 * 공통으로 수행되는 셋업 단계를 담당한다:
 * 1. User + AI 서비스 스냅샷 병렬 로딩
 * 2. UAK 검증 → UserContext 생성
 * 3. API 키 선택 → 복호화
 * 4. 모델 라우팅 (type 기반 필터링 + priceLevel RR, ModelPreference)
 * 5. 히스토리 메타데이터 초기화
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RequestOrchestrationService {

    private final SnapshotService snapshotService;
    private final ValidationService validationService;
    private final KeySelectionService keySelectionService;
    private final KeyDecryptService keyDecryptService;
    private final ModelRouteService modelRouteService;
    private final HistoryService historyService;

    /**
     * 사용자가 직접 지정한 모델 선택
     * body의 modelCode가 availableModels 내에 존재하고 요청 type과 일치하는지 검증 후 반환.
     * 검증 실패 시 NO_AVAILABLE_MODELS 에러.
     */
    public ModelDetail selectModelByUser(AiServiceConfig aiSnapshot, String modelCode, String modelType) {
        return modelRouteService.selectModelByUser(aiSnapshot, modelCode, modelType);
    }

    /**
     * 공통 셋업 실행 → OrchestrationContext 반환
     *
     * @param aiServiceName     AI 서비스명 (openai / gemini / claude)
     * @param userApiKey        사용자 API 키 (UAK)
     * @param modelType         요청 타입 (MULTIMODAL(TEXT) / EMBEDDING / IMAGE_GEN )
     * @param transactionId     분산 추적용 트랜잭션 ID
     * @param hasUserModel      유저 모델 선택 여부.
     *                          사용자가 body에 modelCode를 직접 지정한 경우 true로 호출.
     *                          routeModel()은 내부적으로 RR 카운터를 증가시키므로,
     *                          어차피 결과를 버릴 경우 카운터 오염을 막기 위해 스킵한다.
     * @param modelPreference   modelCode 미지정 시 선택 힌트.
     *                          null = 기존(priceLevel 최저), CHEAP = 최저, PREMIUM = 최고.
     * @param skipServiceAccess true면 UAK 서비스 ACL 생략(RAG 임베딩·인덱싱). EMBEDDING 타입도 동일.
     * @return OrchestrationContext
     */
    public Mono<OrchestrationContext> buildContext(
            String aiServiceName,
            String userApiKey,
            ModelType modelType,
            String transactionId,
            Boolean hasUserModel,
            ModelPreference modelPreference,
            boolean skipServiceAccess
    ) {
        // 1) User + AI 서비스 스냅샷 병렬 로딩
        Mono<UserConfig> userSnapshotMono = snapshotService.buildUserConfigSnapshot(userApiKey);
        Mono<AiServiceConfig> aiSnapshotMono = snapshotService.buildAiServiceSnapshot(aiServiceName);

        boolean checkServiceAccess = modelType != ModelType.EMBEDDING && !skipServiceAccess;

        return Mono.zip(userSnapshotMono, aiSnapshotMono)
                .flatMap(tuple -> {
                    UserConfig userSnapshot = tuple.getT1();
                    AiServiceConfig aiSnapshot = tuple.getT2();

                    String aiServiceId = aiSnapshot.getServiceId().toString();

                    // 2) UAK 검증 → UserContext 생성 (임베딩·RAG 인덱싱은 서비스 ACL 생략)
                    return validationService.validateAndGetUserContext(
                                    userSnapshot, aiServiceName, checkServiceAccess)
                            .flatMap(userContext ->

                                    // 3) API 키 선택
                                    keySelectionService.selectKey(aiSnapshot.getAvailableAiApiKeys(), aiServiceName)
                                            .map(aiApiKeyDetail -> {

                                                String encryptedKey = aiApiKeyDetail.getEncryptedKey();

                                                // 4) 키 복호화
                                                String decryptedKey = keyDecryptService.decryptKey(encryptedKey);
                                                UUID keyId = aiApiKeyDetail.getKeyId();

                                                // 5) 모델 라우팅 (type 기반 필터링 + priceLevel RR)
                                                //  hasUserModel=true → 사용자가 모델 지정 → 라우팅 스킵 (RR 카운터 오염 방지)
                                                //  hasUserModel=false → 모델 없음 → preference 있으면 반영, 없으면 기존(최저가)
                                                var modelDetail = hasUserModel
                                                        ? null
                                                        : modelRouteService.routeModel(
                                                                aiSnapshot,
                                                                modelType.toString().toLowerCase(),
                                                                modelPreference);

                                                // 6) 히스토리 메타데이터 초기화
                                                var metadata = historyService.createMetadata(transactionId, userApiKey, aiServiceName, aiServiceId);
                                                if (modelDetail != null) {
                                                    metadata.setModelCode(modelDetail.getCode());
                                                    metadata.setModelId(modelDetail.getModelId());
                                                }

                                                return new OrchestrationContext(
                                                        userContext,
                                                        aiSnapshot,
                                                        decryptedKey,
                                                        keyId,
                                                        encryptedKey,
                                                        modelDetail,
                                                        metadata
                                                );
                                            })
                            );
                });
    }

    /** preference 지정, ACL 기본 적용. */
    public Mono<OrchestrationContext> buildContext(
            String aiServiceName,
            String userApiKey,
            ModelType modelType,
            String transactionId,
            Boolean hasUserModel,
            ModelPreference modelPreference
    ) {
        return buildContext(aiServiceName, userApiKey, modelType, transactionId, hasUserModel, modelPreference, false);
    }

    /** 하위 호환: preference 미지정 → 기존 라우팅(서비스 내 priceLevel 최저). */
    public Mono<OrchestrationContext> buildContext(
            String aiServiceName,
            String userApiKey,
            ModelType modelType,
            String transactionId,
            Boolean hasUserModel
    ) {
        return buildContext(aiServiceName, userApiKey, modelType, transactionId, hasUserModel, null, false);
    }
}
