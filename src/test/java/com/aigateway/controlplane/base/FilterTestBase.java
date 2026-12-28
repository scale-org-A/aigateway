package com.aigateway.controlplane.base;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Filter/WebFilter 테스트를 위한 베이스 클래스 (통합 테스트)
 *
 * <p>@SpringBootTest로 전체 Spring Context를 로드하여 Filter Chain을 검증합니다.</p>
 * <p>MVC Servlet Filter, WebFlux WebFilter, Gateway GlobalFilter 모두 지원합니다.</p>
 *
 * <p><strong>제공 기능:</strong></p>
 * <ul>
 *   <li>HTTP 메서드: get(), post(), put(), delete(), patch()</li>
 *   <li>JSON 유틸리티: toJson(), fromJson()</li>
 * </ul>
 *
 * <p><strong>Security/JWT 테스트:</strong> SecurityTestBase 사용</p>
 * <p><strong>사용 예제:</strong> {@link com.aigateway.controlplane.examples.ExampleFilterTest}</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class FilterTestBase {

    /**
     * WebTestClient - 실제 서버에 요청을 보내는 클라이언트
     *
     * <p>동작 방식:</p>
     * - RANDOM_PORT로 실제 서버가 구동됨
     * - 모든 Filter/Interceptor가 실제로 동작
     * - 전체 요청 라이프사이클 테스트 가능
     */
    @Autowired
    protected WebTestClient webTestClient;

    /**
     * JSON 직렬화/역직렬화를 위한 ObjectMapper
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
    // 확장 포인트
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
     *         .header("X-API-Key", getDefaultApiKey())
     *         .header("Authorization", "Bearer " + getDefaultToken())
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
     * 각 테스트 실행 전 공통 설정
     * 자식 클래스에서 오버라이드 가능
     *
     * <p>Phase 2 확장 예시:</p>
     * <pre>
     * {@code
     * @Override
     * @BeforeEach
     * protected void setUp() {
     *     // DB 초기화
     *     // Cache 클리어
     *     // Rate Limiter 리셋
     * }
     * }
     * </pre>
     */
    @BeforeEach
    protected void setUp() {
        // Phase 1: 아무것도 하지 않음
        // TODO Phase 2: 공통 초기화 로직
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
