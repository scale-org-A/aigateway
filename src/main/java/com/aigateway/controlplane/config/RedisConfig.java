package com.aigateway.controlplane.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.aigateway.controlplane.redis.handler.UnknownPropertyLoggingHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 설정 (Reactive)
 * JSON 직렬화/역직렬화를 통해 Java 객체와 Redis 간 자동 매핑을 지원합니다.
 * WebFlux 환경에서 비동기 처리를 위해 ReactiveRedisTemplate를 사용합니다.
 */
@Slf4j
@Configuration
public class RedisConfig {


    @Bean
    public ObjectMapper redisObjectMapper() {
        ObjectMapper om = new ObjectMapper();

        om.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);  // private 필드 직접 접근 허용
        om.registerModule(new JavaTimeModule());  // Java 8 날짜/시간 타입 지원
        om.addHandler(new UnknownPropertyLoggingHandler());  // Unknown 필드 로깅

        // ✅ 멀티서비스 공유 Redis면 이거 켜면 안됨 (FQCN 박힘)
        // om.activateDefaultTyping(...);  // ❌ 제거
        return om;
    }

    @Bean
    public ReactiveRedisTemplate<String, Object> reactiveRedisTemplate(
            ReactiveRedisConnectionFactory connectionFactory,
            ObjectMapper redisObjectMapper
    ) {
        // 🔍 여기서 실제 Redis 연결 정보 찍기
        try {
            if (connectionFactory instanceof org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory cf) {
                log.info("Redis 연결 정보 - host={}, port={}, db={}", cf.getHostName(), cf.getPort(), cf.getDatabase());
            } else {
                log.info("Redis 연결 정보 - factory type={}", connectionFactory.getClass().getName());
            }
        } catch (Exception e) {
            log.info("Redis 연결 정보 로깅 중 오류: {}", e.getMessage());
        }

        Jackson2JsonRedisSerializer<Object> serializer =
                new Jackson2JsonRedisSerializer<>(redisObjectMapper, Object.class);

        RedisSerializationContext<String, Object> ctx = RedisSerializationContext
                .<String, Object>newSerializationContext(new StringRedisSerializer())
                .key(new StringRedisSerializer())
                .value(serializer)
                .hashKey(new StringRedisSerializer())
                .hashValue(serializer)
                .build();

        return new ReactiveRedisTemplate<>(connectionFactory, ctx);
    }
}
