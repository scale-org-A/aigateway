package com.aigateway.controlplane.config;

import com.aigateway.controlplane.redis.listener.RedisMessageListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;

/**
 * Redis Pub/Sub 설정
 *
 * 구독 채널:
 * - config:refresh : 설정 변경 알림 (단일 채널, 메시지로 구분)
 *
 * 흐름:
 * 1. CP Admin API: Redis 데이터 업데이트 후 PUBLISH config:refresh "openai"
 * 2. 모든 Gateway 서버: RedisMessageListener.onMessage() 트리거
 * 3. ConfigCacheService.refreshAiService("openai") 호출 → Redis 재조회하여 캐시 갱신
 * 4. ConfigRefreshedEvent 발행
 * 5. 이벤트 리스너들이 필요시 후처리 수행 (WebClient 재생성 등)
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class RedisPubSubConfig {

    private final RedisMessageListener redisMessageListener;

    /**
     * Redis 메시지 리스너 컨테이너
     * Redis Pub/Sub 메시지를 수신하여 리스너에게 전달합니다.
     */
    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(
            RedisConnectionFactory connectionFactory,
            MessageListenerAdapter listenerAdapter
    ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        //채널 구독
        container.addMessageListener(listenerAdapter, new ChannelTopic("event:aigw"));

        log.info("Redis Pub/Sub listener registered for channels: config:refresh");
        return container;
    }

    /**
     * 메시지 리스너 어댑터
     * Redis 메시지를 받아서 RedisMessageListener.onMessage()로 전달합니다.
     */
    @Bean
    public MessageListenerAdapter listenerAdapter() {
        return new MessageListenerAdapter(redisMessageListener, "onMessage");
    }
}
