package com.aigateway.controlplane.redis.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class RedisValueConverter {
    private final ObjectMapper redisObjectMapper;

    public <T> List<T> toList(Object raw, Class<T> clazz) {
        if (raw == null) return List.of();
        List<?> list = (List<?>) raw;
        return list.stream()
                .map(o -> redisObjectMapper.convertValue(o, clazz))
                .toList();
    }

    public <T> T toObject(Object raw, Class<T> clazz) {
        if (raw == null) return null;
        return redisObjectMapper.convertValue(raw, clazz);
    }
}

