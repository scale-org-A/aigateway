package com.aigateway.controlplane.base;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Controller 테스트를 위한 베이스 클래스 (MVC/WebFlux 모두 지원)
 *
 * <p>WebTestClient 기반으로 Controller 로직을 테스트합니다.</p>
 * <p>@WebMvcTest 또는 @WebFluxTest와 함께 사용합니다.</p>
 *
 * <p><strong>제공 기능:</strong></p>
 * <ul>
 *   <li>HTTP 메서드: get(), post(), put(), delete(), patch()</li>
 *   <li>JSON 유틸리티: toJson(), fromJson()</li>
 * </ul>
 *
 * <p><strong>사용 예제:</strong> HealthControllerTest 참고</p>
 */
@AutoConfigureWebTestClient
public abstract class ControllerTestBase {

    /**
     * WebTestClient - MVC와 WebFlux 둘 다 지원하는 테스트 클라이언트
     *
     * <p>내부 동작:</p>
     * - @WebMvcTest와 함께 사용 시: MockMvc를 래핑하여 동작
     * - @WebFluxTest와 함께 사용 시: 직접 Reactive 스택 사용
     */
    @Autowired
    protected WebTestClient webTestClient;

    /**
     * JSON 직렬화/역직렬화를 위한 ObjectMapper
     * Spring Boot가 자동으로 설정한 ObjectMapper 사용
     */
    @Autowired
    protected ObjectMapper objectMapper;

    // ========================================
    // HTTP 메서드 - 기본 CRUD 작업
    // ========================================

    /**
     * GET 요청을 수행합니다.
     *
     * @param uri 요청 URI (예: "/api/users/1")
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec get(String uri) {
        return performRequest(webTestClient.get().uri(uri));
    }

    /**
     * POST 요청을 수행합니다.
     *
     * @param uri 요청 URI
     * @param body 요청 본문 객체 (자동으로 JSON 변환됨)
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec post(String uri, Object body) {
        return performRequest(webTestClient.post()
                .uri(uri)
                .bodyValue(body));
    }

    /**
     * PUT 요청을 수행합니다.
     *
     * @param uri 요청 URI
     * @param body 요청 본문 객체 (자동으로 JSON 변환됨)
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec put(String uri, Object body) {
        return performRequest(webTestClient.put()
                .uri(uri)
                .bodyValue(body));
    }

    /**
     * DELETE 요청을 수행합니다.
     *
     * @param uri 요청 URI
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec delete(String uri) {
        return performRequest(webTestClient.delete().uri(uri));
    }

    /**
     * PATCH 요청을 수행합니다.
     *
     * @param uri 요청 URI
     * @param body 요청 본문 객체 (자동으로 JSON 변환됨)
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec patch(String uri, Object body) {
        return performRequest(webTestClient.patch()
                .uri(uri)
                .bodyValue(body));
    }

    // ========================================
    // 확장 포인트 - Phase 2에서 구현
    // ========================================

    /**
     * 모든 요청에 공통 헤더를 추가합니다.
     *
     * <p>현재 상태 (Phase 1):</p>
     * - Content-Type: application/json 만 설정
     *
     * <p>Phase 2 확장 예시:</p>
     * <pre>
     * {@code
     * @Override
     * protected WebTestClient.RequestHeadersSpec<?> addCommonHeaders(
     *         WebTestClient.RequestHeadersSpec<?> spec) {
     *     return spec
     *         .header("X-API-Key", getApiKey())
     *         .header("Authorization", "Bearer " + getJwtToken())
     *         .contentType(MediaType.APPLICATION_JSON);
     * }
     * }
     * </pre>
     *
     * @param spec WebTestClient 요청 스펙
     * @return 헤더가 추가된 스펙
     */
    protected WebTestClient.RequestHeadersSpec<?> addCommonHeaders(
            WebTestClient.RequestHeadersSpec<?> spec) {
        // Phase 1: Content-Type만 설정
        return spec.header("Content-Type", MediaType.APPLICATION_JSON_VALUE);

        // TODO Phase 2: 인증 헤더 추가
        // .header("X-API-Key", getApiKey())
        // .header("Authorization", "Bearer " + getJwtToken())
    }

    /**
     * 실제 WebTestClient 요청을 수행합니다.
     * addCommonHeaders()를 통해 공통 헤더가 자동으로 추가됩니다.
     *
     * @param spec WebTestClient 요청 스펙
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    private WebTestClient.ResponseSpec performRequest(
            WebTestClient.RequestHeadersSpec<?> spec) {
        return addCommonHeaders(spec).exchange();
    }

    /**
     * 인증 관련 Mock 설정을 초기화합니다.
     *
     * <p>현재 상태 (Phase 1):</p>
     * - 아무 작업도 하지 않음
     *
     * <p>Phase 2 확장 예시:</p>
     * <pre>
     * {@code
     * @Override
     * @BeforeEach
     * protected void setUpAuth() {
     *     // API Key 기본 Mock
     *     when(apiKeyService.validate(DEFAULT_API_KEY))
     *         .thenReturn(new ApiKey(DEFAULT_API_KEY, true));
     *
     *     // Rate Limit 기본 Mock
     *     when(rateLimitService.isAllowed(any()))
     *         .thenReturn(true);
     *
     *     // Token 기본 Mock
     *     when(tokenService.getRemainingTokens(any()))
     *         .thenReturn(10000);
     *
     *     // WebFlux용 Reactive Mock (필요 시)
     *     when(apiKeyService.validateReactive(DEFAULT_API_KEY))
     *         .thenReturn(Mono.just(new ApiKey(DEFAULT_API_KEY, true)));
     * }
     * }
     * </pre>
     */
    @BeforeEach
    protected void setUpAuth() {
        // Phase 1: 아무것도 하지 않음
        // TODO Phase 2: 인증 관련 기본 Mock 설정
    }

    // ========================================
    // 유틸리티 메서드
    // ========================================

    /**
     * 객체를 JSON 문자열로 변환합니다.
     *
     * @param obj 변환할 객체
     * @return JSON 문자열
     * @throws Exception 직렬화 실패 시
     */
    protected String toJson(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    /**
     * JSON 문자열을 객체로 변환합니다.
     *
     * @param json JSON 문자열
     * @param clazz 변환할 클래스 타입
     * @param <T> 반환 타입
     * @return 역직렬화된 객체
     * @throws Exception 역직렬화 실패 시
     */
    protected <T> T fromJson(String json, Class<T> clazz) throws Exception {
        return objectMapper.readValue(json, clazz);
    }
}
