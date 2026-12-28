package com.aigateway.controlplane.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 설정 캐시 갱신 완료 이벤트
 *
 * ConfigCacheService.refresh() 완료 시 발행되며,
 * 이 이벤트를 리스닝하는 컴포넌트들이 자동으로 재초기화됩니다.
 *
 * 사용 예:
 * - AiServiceAdapterImpl: WebClient 재생성
 * - 향후 추가 컴포넌트: 설정 기반 초기화
 */
@Getter
public class ConfigRefreshedEvent extends ApplicationEvent {

    private final String message;

    public ConfigRefreshedEvent(Object source, String message) {
        super(source);
        this.message = message;
    }
}