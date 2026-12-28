package com.aigateway.controlplane.service;

import com.aigateway.controlplane.domain.dto.AiServiceConfig;
import com.aigateway.controlplane.domain.dto.ModelDetail;
import com.aigateway.controlplane.domain.enums.ModelPreference;
import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ServerErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class ModelRouteService {

    public record ServiceModelSelection(String serviceName, ModelDetail model) {}

    // Round-Robin을 위한 전역 카운터
    // AtomicInteger: 멀티스레드 환경에서 안전하게 ++ 할 수 있도록 원자적으로 증가시킴
    private final AtomicInteger rrCounter = new AtomicInteger(0);

    /**
     * 모델 라우팅 — type 필터 후 {@link ModelPreference} 기준 priceLevel 선택.
     * preference 미지정 시 기존과 동일하게 최저가. 동률이면 Round-Robin.
     */
    public ModelDetail routeModel(AiServiceConfig aiServiceConfig, String type, ModelPreference preference) {
        List<ModelDetail> allAvailableModels = aiServiceConfig.getAvailableModels();

        if (allAvailableModels == null || allAvailableModels.isEmpty()) {
            throw new BizException(ServerErrorCode.NO_AVAILABLE_MODELS);
        }

        // multimodal 요청은 기존 "text" 타입 모델도 수락 (하위 호환)
        List<String> acceptedTypes = "multimodal".equals(type)
                ? List.of("multimodal", "text")
                : List.of(type);

        List<ModelDetail> filteredByType = allAvailableModels.stream()
                .filter(m -> acceptedTypes.contains(m.getType()))
                .toList();

        if (filteredByType.isEmpty()) {
            throw new BizException(ServerErrorCode.NO_AVAILABLE_MODELS);
        }

        return preference == ModelPreference.PREMIUM
                ? selectHighPriceModelWithRR(filteredByType)
                : selectLowPriceModelWithRR(filteredByType);
    }

    /** 하위 호환: preference 미지정 시 기존(최저가). */
    public ModelDetail routeModel(AiServiceConfig aiServiceConfig, String type) {
        return routeModel(aiServiceConfig, type, null);
    }

    /**
     * 허용 서비스 전체 후보 중 priceLevel 최저 모델 선택 (동률이면 Round-Robin).
     */
    public ServiceModelSelection selectCheapestAmong(List<ServiceModelSelection> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            throw new BizException(ServerErrorCode.NO_AVAILABLE_MODELS);
        }

        Integer minPrice = candidates.stream()
                .map(c -> c.model().getPriceLevel())
                .filter(Objects::nonNull)
                .min(Integer::compareTo)
                .orElse(null);

        List<ServiceModelSelection> pool = (minPrice == null)
                ? candidates
                : candidates.stream()
                .filter(c -> minPrice.equals(c.model().getPriceLevel()))
                .toList();

        if (pool.isEmpty()) {
            throw new BizException(ServerErrorCode.NO_AVAILABLE_MODELS);
        }

        int idx = Math.floorMod(rrCounter.getAndIncrement(), pool.size());
        return pool.get(idx);
    }

    /**
     * 사용자가 모델을 선택한 경우
     */
    public ModelDetail selectModelByUser(AiServiceConfig aiServiceConfig, String modelCode, String type) {
        List<ModelDetail> allAvailableModels = aiServiceConfig.getAvailableModels();

        if (allAvailableModels == null || allAvailableModels.isEmpty()) {
            throw new BizException(ServerErrorCode.NO_AVAILABLE_MODELS);
        }

        // multimodal 요청은 기존 "text" 타입 모델도 수락 (하위 호환)
        List<String> acceptedTypes = "multimodal".equals(type)
                ? List.of("multimodal", "text")
                : List.of(type);

        List<ModelDetail> filteredByType = allAvailableModels.stream()
                .filter(m -> acceptedTypes.contains(m.getType()))
                .toList();

        return filteredByType.stream()
                .filter(m -> modelCode.equals(m.getCode()))
                .findFirst()
                .orElseThrow(() -> new BizException(ServerErrorCode.NO_AVAILABLE_MODELS));
    }

    /**
     * 가장 저렴한 모델(priceLevel이 가장 낮은 모델)을 우선 선택하되,
     * 동일 priceLevel(동률)이 여러 개면 Round-Robin으로 분산 선택
     */
    private ModelDetail selectLowPriceModelWithRR(List<ModelDetail> models) {
        Integer minPrice = models.stream()
                .map(ModelDetail::getPriceLevel)
                .filter(Objects::nonNull)
                .min(Integer::compareTo)
                .orElse(null);

        List<ModelDetail> candidates = (minPrice == null)
                ? models
                : models.stream()
                .filter(m -> minPrice.equals(m.getPriceLevel()))
                .toList();

        return pickWithRR(candidates);
    }

    /**
     * 가장 비싼 모델(priceLevel이 가장 높은 모델)을 우선 선택하되,
     * 동일 priceLevel(동률)이 여러 개면 Round-Robin으로 분산 선택
     */
    private ModelDetail selectHighPriceModelWithRR(List<ModelDetail> models) {
        Integer maxPrice = models.stream()
                .map(ModelDetail::getPriceLevel)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(null);

        List<ModelDetail> candidates = (maxPrice == null)
                ? models
                : models.stream()
                .filter(m -> maxPrice.equals(m.getPriceLevel()))
                .toList();

        return pickWithRR(candidates);
    }

    private ModelDetail pickWithRR(List<ModelDetail> candidates) {
        if (candidates.isEmpty()) {
            throw new BizException(ServerErrorCode.NO_AVAILABLE_MODELS);
        }
        int idx = Math.floorMod(rrCounter.getAndIncrement(), candidates.size());
        return candidates.get(idx);
    }
}
