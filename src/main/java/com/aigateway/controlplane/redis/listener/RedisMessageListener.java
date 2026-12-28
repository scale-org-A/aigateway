package com.aigateway.controlplane.redis.listener;

import com.aigateway.controlplane.redis.handler.RedisMessageHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisMessageListener {

    private final RedisMessageHandler handler;

    /**
     * Redis Pub/Sub 메시지 수신 핸들러
     * 채널 설계:
     * - channel: "config:refresh"
     *
     * 메시지 형식:
     * - "{method}:{entity}:{id}" (단건 업데이트)
     * - "all" 또는 "refresh:all" (전체 캐시 리로드 - Redis 재기동 시)
     */
    public void onMessage(String message, String channel) {
        // 1) 수신 로그 (디버깅용)
        log.debug("Redis Pub/Sub 메시지 수신: channel={}, message={}", channel, message);

        // 2) 방어 로직 (빈 메시지 무시)
        if (message == null || message.isBlank()) {
            log.warn("Redis 메시지가 비어있음: channel={}", channel);
            return;
        }
        // 3) 정규화 (공백 제거 + 소문자)
        String msg = message.trim();

        // 4) 캐시 갱신 위임
        // - 성공/실패 로깅만 하고 끝 (Listener가 추가 분기/판단 X)
        handler.handle(msg)
                .onErrorResume(e -> {
                    log.error("캐시 갱신 실패: channel={}, message={}, error={}", channel, msg, e.getMessage());
                    return Mono.empty();
                })
                .subscribe();
    }
}
