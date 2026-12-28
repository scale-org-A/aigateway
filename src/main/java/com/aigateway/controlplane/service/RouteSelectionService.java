package com.aigateway.controlplane.service;

import com.aigateway.controlplane.cache.CacheService;
import com.aigateway.controlplane.cache.SnapshotService;
import com.aigateway.controlplane.domain.dto.ModelDetail;
import com.aigateway.controlplane.domain.dto.ModelPerformanceStat;
import com.aigateway.controlplane.domain.dto.UserServiceAccess;
import com.aigateway.controlplane.domain.entity.AiModelDTO;
import com.aigateway.controlplane.domain.entity.AiServiceDTO;
import com.aigateway.controlplane.domain.enums.ModelPreference;
import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ServerErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * 성능 통계 기반 AI 모델 라우팅 선택 서비스
 * admin이 1시간마다 ES 집계 결과를 Redis → CacheService.State에 적재.
 * 요청마다 메모리에서 읽으므로 Redis 조회 없음.
 *
 * 점수 계산: 속도 60% + 비용 40% (값이 낮을수록 좋음, 정규화 후 가중 합산)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RouteSelectionService {

    /** chat/stream·QA 공통 가상 서비스명 — DB 등록 provider가 아님 */
    public static final String VIRTUAL_SERVICE_NAME = "route";

    private static final double WEIGHT_LATENCY = 0.6;
    private static final double WEIGHT_COST    = 0.4;

    private static final List<String> ROUTE_ACCEPTED_MODEL_TYPES = List.of("multimodal", "text");

    private final CacheService cacheService;
    private final SnapshotService snapshotService;
    private final ModelRouteService modelRouteService;

    public static boolean isVirtualRoute(String serviceName) {
        return serviceName != null && VIRTUAL_SERVICE_NAME.equals(serviceName.toLowerCase());
    }

    /**
     * 유저 허용 서비스 내 최적 (serviceName, modelCode) — chat/stream·QA 동일 진입점.
     * preference 미지정 시 속도+비용 기반 선택(기존). {@link ModelPreference#CHEAP}이면 최저가.
     */
    public Mono<ModelPerformanceStat> resolveRouteForUser(String userApiKey) {
        return resolveRouteForUser(userApiKey, null);
    }

    public Mono<ModelPerformanceStat> resolveRouteForUser(String userApiKey, ModelPreference preference) {
        return snapshotService.buildUserConfigSnapshot(userApiKey)
                .map(userConfig -> {
                    List<String> allowedServiceNames = userConfig.getAllowedServices().stream()
                            .map(UserServiceAccess::getServiceName)
                            .toList();
                    if (preference == ModelPreference.CHEAP) {
                        return selectCheapest(allowedServiceNames, false);
                    }
                    return selectBestRoute(allowedServiceNames);
                });
    }

    /**
     * 유저 허용 서비스 내에서 최적 모델을 선택한다.
     *
     * @param allowedServiceNames 유저의 allowedServices 이름 목록
     * @return 선택된 ModelPerformanceStat (serviceName + modelCode 포함)
     */
    public ModelPerformanceStat selectBestRoute(List<String> allowedServiceNames) {
        List<String> normalizedAllowed = allowedServiceNames.stream()
                .map(String::toLowerCase)
                .toList();

        List<ModelPerformanceStat> candidates = cacheService.current().modelStatByCode().values().stream()
                .filter(s -> normalizedAllowed.contains(s.getServiceName().toLowerCase()))
                .filter(s -> s.getAvgLatencyMs() != null && s.getAvgCostScore() != null)
                .toList();

        if (candidates.isEmpty()) {
            return selectCheapest(allowedServiceNames, true);
        }

        long minLatency = candidates.stream().mapToLong(ModelPerformanceStat::getAvgLatencyMs).min().getAsLong();
        double minCost  = candidates.stream().mapToDouble(ModelPerformanceStat::getAvgCostScore).min().getAsDouble();

        // 비율 기반 점수: 최솟값 대비 배수로 계산하여 실제 크기 차이를 반영
        // 최솟값이 0이면 나눗셈 방지
        double baseLatency = Math.max(1.0, minLatency);
        double baseCost    = Math.max(1e-9, minCost);

        ModelPerformanceStat best = candidates.stream()
                .min(Comparator.comparingDouble(s -> {
                    double ratioLatency = s.getAvgLatencyMs() / baseLatency;
                    double ratioCost    = s.getAvgCostScore()  / baseCost;
                    return WEIGHT_LATENCY * ratioLatency + WEIGHT_COST * ratioCost;
                }))
                .orElseThrow(() -> new BizException(ServerErrorCode.NO_AVAILABLE_MODELS));

        log.debug("Route 선택: service={}, model={}, latency={}ms, costScore={}",
                best.getServiceName(), best.getModelCode(),
                best.getAvgLatencyMs(), best.getAvgCostScore());
        return best;
    }

    /**
     * 허용 서비스 내 최저가(text/multimodal) 모델 선택.
     *
     * @param asStatsFallback true면 성능 통계 부재 fallback(WARN), false면 Graph RAG 등 의도적 CHEAP(INFO)
     */
    private ModelPerformanceStat selectCheapest(List<String> allowedServiceNames, boolean asStatsFallback) {
        List<ModelRouteService.ServiceModelSelection> eligible = new ArrayList<>();
        CacheService.State state = cacheService.current();

        for (String allowedServiceName : allowedServiceNames) {
            if (allowedServiceName == null || allowedServiceName.isBlank()) {
                continue;
            }
            AiServiceDTO service = state.aiServiceByName().get(allowedServiceName.toLowerCase());
            if (service == null) {
                continue;
            }
            UUID serviceId = service.getServiceId();
            for (AiModelDTO model : state.aiModelById().values()) {
                if (!serviceId.equals(model.getServiceId())) {
                    continue;
                }
                if (!Boolean.TRUE.equals(model.getIsActive()) || Boolean.TRUE.equals(model.getIsDeleted())) {
                    continue;
                }
                if (!ROUTE_ACCEPTED_MODEL_TYPES.contains(model.getType())) {
                    continue;
                }
                eligible.add(new ModelRouteService.ServiceModelSelection(
                        service.getServiceName(),
                        toModelDetail(model)
                ));
            }
        }

        if (eligible.isEmpty()) {
            log.warn("Route 후보 없음(통계·fallback 모두 실패). allowedServices={}", allowedServiceNames);
            throw new BizException(ServerErrorCode.NO_AVAILABLE_MODELS);
        }

        ModelRouteService.ServiceModelSelection picked = modelRouteService.selectCheapestAmong(eligible);
        if (asStatsFallback) {
            log.warn("Route 성능 통계 없음 → 최저가 모델 fallback. service={}, model={}, priceLevel={}",
                    picked.serviceName(), picked.model().getCode(), picked.model().getPriceLevel());
        } else {
            log.info("Route CHEAP 선택. service={}, model={}, priceLevel={}",
                    picked.serviceName(), picked.model().getCode(), picked.model().getPriceLevel());
        }

        return ModelPerformanceStat.builder()
                .serviceName(picked.serviceName())
                .modelCode(picked.model().getCode())
                .build();
    }

    private static ModelDetail toModelDetail(AiModelDTO model) {
        // fallback 선택/로깅에는 code·priceLevel·type만 사용한다.
        // maxResToken은 primitive long이라 null 시 언박싱 NPE가 나므로 세팅하지 않는다.
        return ModelDetail.builder()
                .code(model.getModelCode())
                .priceLevel(model.getPriceLevel())
                .type(model.getType())
                .build();
    }
}
