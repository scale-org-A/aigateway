package com.aigateway.controlplane.cache;

import com.aigateway.controlplane.domain.dto.*;
import com.aigateway.controlplane.domain.entity.*;
import com.aigateway.controlplane.domain.enums.ApiKeyStatus;
import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ClientErrorCode;
import com.aigateway.controlplane.tracing.TracingContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Entity 기반 스냅샷 생성 서비스
 * <p>
 * 역할:
 * - 서버 시작 시 9개 Entity를 Redis에서 조회하여 메모리에 저장
 * - 요청 시 메모리의 Entity들을 조합하여 AiServiceConfig, UserConfig 스냅샷 생성
 * - Pub/Sub 갱신 시 Entity 재로드
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SnapshotService {

    private final CacheService cacheService;

    private static final UUID FALLBACK_WEBCLIENT_CONFIG_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000000");

    /**
     * AiServiceConfig 스냅샷 생성
     *
     * @param serviceName AI 서비스명 (예: openai, claude, gemini)
     * @return AiServiceConfig 스냅샷
     */
    public Mono<AiServiceConfig> buildAiServiceSnapshot(String serviceName) {

        // TracingContext.deferWithMdc()로 래핑 - 람다 진입 시점에 MDC 동기화
        return TracingContext.deferWithMdc(ctx -> {
                    log.debug("AiServiceConfig 스냅샷 생성 시작: {}", serviceName);

                    return Mono.fromCallable(() -> {
                        CacheService.State s = cacheService.current();

                        // 1) 서비스 조회
                        AiServiceDTO service = s.aiServiceByName().get(serviceName);
                        if (service == null) {
                            throw new BizException(ClientErrorCode.UNSUPPORTED_AI_SERVICE);
                        }
                        UUID serviceId = service.getServiceId();

                        // 2) 사용 가능한 API 키 리스트
                        List<AiApiKeyDetail> availableKeys = s.aiApiKeyById().values().stream()
                                .filter(key -> serviceId.equals(key.getServiceId()))
                                .filter(key -> Boolean.TRUE.equals(key.getIsActivated()))
                                .filter(key -> Boolean.FALSE.equals(key.getIsDeleted()))
                                .filter(key -> key.getKeyStatus() != null
                                        && ApiKeyStatus.NORMAL.name().equals(key.getKeyStatus()))
                                .map(this::convertToAiApiKeyDetail)
                                .toList();

                        // 3) 사용 가능한 모델 리스트
                        List<ModelDetail> availableModels = s.aiModelById().values().stream()
                                .filter(model -> serviceId.equals(model.getServiceId()))
                                .filter(model -> Boolean.TRUE.equals(model.getIsActive()))
                                .filter(model -> Boolean.FALSE.equals(model.getIsDeleted()))
                                .map(this::convertToModelDetail)
                                .toList();

                        // 4) 글로벌 프롬프트 리스트
                        Set<UUID> promptIds = s.promptSerivces().values().stream()
                                .filter(map -> serviceId.equals(map.getServiceId()))
                                .filter(map -> Boolean.FALSE.equals(map.getIsDeleted()))
                                .map(PromptServiceMapDTO::getPromptId)
                                .collect(Collectors.toSet());

                        List<PromptDetail> availablePrompts = promptIds.stream()
                                .map(s.promptById()::get)
                                .filter(Objects::nonNull)
                                .filter(prompt -> Boolean.FALSE.equals(prompt.getIsDeleted()))
                                .map(this::convertToPromptDetail)
                                .toList();

                        return AiServiceConfig.builder()
                                .serviceName(serviceName)
                                .serviceId(serviceId)
                                .availableAiApiKeys(availableKeys)
                                .availableModels(availableModels)
                                .availablePrompts(availablePrompts)
                                .build();
                    });
                })
                .doOnNext(cfg -> log.debug("AiServiceConfig 스냅샷 생성 완료: {}, 모델 {}개, 프롬프트 {}개",
                        serviceName,
                        cfg.getAvailableModels().size(),
                        cfg.getAvailablePrompts().size()
                ));
    }


    /**
     * UserConfig 스냅샷 생성 (요청 시 메모리 조합)
     */
    public Mono<UserConfig> buildUserConfigSnapshot(String uakHeaderValue) {

        // TracingContext.deferWithMdc()로 래핑 - 람다 진입 시점에 MDC 동기화
        return TracingContext.deferWithMdc(ctx -> {
                    log.debug("UserConfig 스냅샷 생성 시작: {}", maskApiKey(uakHeaderValue));
                    // 형태 통일 (항상 같은 구간에서 찍히게)
                    log.debug("현재 State에 로드된 UAK 수: {}", cacheService.current().userAccessKeyByUakKey().size());
                    log.debug("요청된 UAK 헤더 값: {}", uakHeaderValue);

                    return Mono.fromCallable(() -> {
                        CacheService.State s = cacheService.current();

                        // 1) uak 조회
                        UserAccessKeyDTO uak = s.userAccessKeyByUakKey().get(uakHeaderValue);
                        if (uak == null) {
                            throw new BizException(ClientErrorCode.INVALID_API_KEY);
                        }

                        UUID uakId = uak.getUakId();
                        UUID userNo = uak.getUserNo();

                        // 2) 허용된 서비스 ID 목록
                        List<UUID> allowedServiceIds = s.uakScopeById().values().stream()
                                .filter(scope -> userNo.equals(scope.getUserNo()))
                                .filter(scope -> Boolean.FALSE.equals(scope.getIsDeleted()))
                                .map(UserAccessKeyScopeDTO::getServiceId)
                                .toList();

                        // 3) allowedServices 조립
                        List<UserServiceAccess> allowedServices = allowedServiceIds.stream()
                                .map(serviceId -> {
                                    AiServiceDTO service = s.aiServiceById().get(serviceId);
                                    if (service == null) return null;

                                    // 4) 서비스별 유저 프롬프트 필터링
                                    Set<UUID> servicePromptIds = s.promptSerivces().values().stream()
                                            .filter(map -> serviceId.equals(map.getServiceId()))
                                            .filter(map -> Boolean.FALSE.equals(map.getIsDeleted()))
                                            .map(PromptServiceMapDTO::getPromptId)
                                            .collect(Collectors.toSet());

                                    List<PromptDetail> serviceUserPrompts = servicePromptIds.stream()
                                            .map(s.promptById()::get)
                                            .filter(Objects::nonNull)
                                            .filter(prompt -> Boolean.FALSE.equals(prompt.getIsDeleted()))
                                            .filter(prompt -> userNo.equals(prompt.getUserNo()))
                                            .map(this::convertToPromptDetail)
                                            .toList();

                                    return UserServiceAccess.builder()
                                            .serviceId(serviceId.toString())
                                            .serviceName(service.getServiceName())
                                            .availablePrompts(serviceUserPrompts)
                                            .build();
                                })
                                .filter(Objects::nonNull)
                                .toList();

                        return UserConfig.builder()
                                .userNo(userNo.toString())
                                .uakId(uakId.toString())
                                .userKeyName(uak.getKeyName())
                                .keyStatus(uak.getKeyStatus())
                                .allowedServices(allowedServices)
                                .build();
                    });
                })
                .doOnNext(cfg -> log.debug("UserConfig 스냅샷 생성 완료: {}, 허용 서비스 {}개",
                        maskApiKey(uakHeaderValue),
                        cfg.getAllowedServices().size()
                ));
    }

    public Mono<WebClientConfigDTO> buildWebClientSnapShot() {
        // TracingContext.deferWithMdc()로 래핑 - 람다 진입 시점에 MDC 동기화
        return TracingContext.deferWithMdc(ctx -> {
            log.debug("WebClientConfig 스냅샷 생성 시작");

            return Mono.fromCallable(() -> {
                CacheService.State s = cacheService.current();

                return s.webClientConfigs().values().stream()
                        .filter(cfg -> Boolean.TRUE.equals(cfg.getIsActive()))
                        .findFirst()
                        .orElseGet(() -> WebClientConfigDTO.builder()
                                .webClientConfigId(FALLBACK_WEBCLIENT_CONFIG_ID)
                                .connectionTimeoutMs(3000)
                                .responseTimeoutMs(30000)
                                .readTimeoutMs(10000)
                                .writeTimeoutMs(10000)
                                .maxMemorySizeBytes(10 * 1024 * 1024)
                                .maxRetryAttempts(3)
                                .retryBackoffMs(1000)
                                .configName("Fallback WebClient 설정")
                                .isActive(true)
                                .build());
            });
        }).doOnNext(cfg -> log.debug("WebClientConfig 스냅샷 생성 완료: id={}, name={}",
                cfg.getWebClientConfigId(),
                cfg.getConfigName()
        ));
    }
    // ========== 변환 메서드 ==========

    /**
     * AiModelDTO → ModelDetail 변환
     */
    private ModelDetail convertToModelDetail(AiModelDTO model) {
        return ModelDetail.builder()
                .modelId(String.valueOf(model.getModelId()))
                .name(model.getModelName())
                .code(model.getModelCode())
                .maxResToken(model.getMaxResToken())
                .priceLevel(model.getPriceLevel())
                .type(model.getType())
                .build();
    }

    /**
     * PromptDTO → PromptDetail 변환
     */
    private PromptDetail convertToPromptDetail(PromptDTO prompt) {
        return PromptDetail.builder()
                .promptId(prompt.getPromptId().toString())
                .promptName(prompt.getPromptName())
                .content(prompt.getContent())
                .userType(prompt.getUserType())
                .build();
    }

    private AiApiKeyDetail convertToAiApiKeyDetail(AiApiKeyDTO aiApiKey) {
        return AiApiKeyDetail.builder()
                .keyId(aiApiKey.getAiKeyId())
                .encryptedKey(aiApiKey.getEncryptedKey())
                .keyStatus(aiApiKey.getKeyStatus())
                .build();
    }

    /**
     * API Key 마스킹 (로그용)
     *
     * @param userApiKey 사용자 API 키
     * @return 마스킹된 API 키 (앞 8자만 표시)
     */
    private String maskApiKey(String userApiKey) {
        if (userApiKey == null || userApiKey.length() < 8) {
            return "INVALID_KEY";
        }
        return userApiKey.substring(0, 8) + "-****-****-****";
    }
}