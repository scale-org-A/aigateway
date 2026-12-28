package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 모델별 성능 통계 DTO
 * admin이 1시간마다 ES 데이터 기반으로 Redis에 적재
 * key: route:modelstat:{modelCode}
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelPerformanceStat implements Serializable {

    private String serviceName;
    private String modelCode;

    /** 평균 응답 시간 (ms) */
    private Long avgLatencyMs;

    /** 평균 비용 점수 (낮을수록 저렴) */
    private Double avgCostScore;
}
