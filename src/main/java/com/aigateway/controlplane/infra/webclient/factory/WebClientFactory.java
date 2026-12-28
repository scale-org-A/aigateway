package com.aigateway.controlplane.infra.webclient.factory;

import com.aigateway.controlplane.domain.entity.WebClientConfigDTO;
import com.aigateway.controlplane.cache.SnapshotService;
import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.WriteTimeoutHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * WebClient 동적 생성 팩토리
 *
 * CacheService의 메모리 캐시에서 WebClientConfigDTO를 조회하여
 * timeout, buffer size 등의 설정이 적용된 WebClient를 동적으로 생성합니다.
 *
 * 설정 변경 시 CacheService.refresh() 호출 후 새로운 WebClient를 생성하면
 * 변경된 설정이 반영됩니다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebClientFactory {

    private final SnapshotService snapshotService;
    private final WebClient.Builder webClientBuilder;  // Spring이 주입 (tracing 자동 포함)

    /**
     * 메모리 캐시의 설정으로 WebClient 동적 생성
     *
     * @return 설정이 적용된 WebClient 인스턴스
     * @throws RuntimeException WebClientConfig가 메모리에 없을 경우
     */
    public WebClient createWebClient() {
        // 1. 메모리 캐시에서 WebClient 설정 조회
        WebClientConfigDTO config = snapshotService.buildWebClientSnapShot()
                .switchIfEmpty(Mono.error(new IllegalStateException("WebClientConfig not initialized")))
                .block();

        // 2. Netty HttpClient 설정 (timeout 적용)
        HttpClient httpClient = HttpClient.create()
            // 연결 타임아웃: TCP 연결 수립 시간 제한
            .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, config.getConnectionTimeoutMs())
            // 응답 타임아웃: 요청 후 응답 받기까지 시간 제한
            .responseTimeout(Duration.ofMillis(config.getResponseTimeoutMs()))
            // Write 타임아웃 핸들러 추가
            // ReadTimeoutHandler 제거: SSE 스트리밍 시 청크 사이 유휴 시간에 오탐 발생
            .doOnConnected(conn ->
                conn.addHandlerLast(new WriteTimeoutHandler(
                    config.getWriteTimeoutMs(),
                    TimeUnit.MILLISECONDS
                ))
            );

        // 3. WebClient 빌드 및 반환 (Spring의 자동 설정된 빌더 사용 → tracing 자동 전파)
        return webClientBuilder
            // Netty 기반 HTTP 클라이언트 연결
            .clientConnector(new ReactorClientHttpConnector(httpClient))
            // 코덱 설정: 메모리 버퍼 크기 제한
            .codecs(configurer -> configurer
                .defaultCodecs()
                // 인메모리 버퍼 최대 크기 (AI 응답이 클 수 있어서 설정 필요)
                .maxInMemorySize(config.getMaxMemorySizeBytes())
            )
            .build();
    }
}
