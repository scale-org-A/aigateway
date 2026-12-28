package com.aigateway.controlplane.redis.handler;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.deser.DeserializationProblemHandler;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

@Slf4j
public class UnknownPropertyLoggingHandler extends DeserializationProblemHandler {

    public boolean handleUnknownProperty(
            DeserializationContext ctxt,
            JsonParser p,
            JsonDeserializer<?> deserializer,
            Object beanOrClass,
            String propertyName) throws IOException {

        String className = beanOrClass.getClass().getSimpleName();
        Object value = p.readValueAsTree();

        log.warn("Unknown property detected - class: {}, property: {}, value: {}",
                className, propertyName, value);

        // true 반환 = 처리 완료 (에러 발생 안 함)
        return true;
    }
}
