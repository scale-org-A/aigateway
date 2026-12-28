package com.aigateway.controlplane.base;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.Arrays;

/**
 * JWT 인증 테스트를 위한 베이스 클래스
 *
 * <p>FilterTestBase를 상속받아 JWT 토큰 생성 및 인증된 HTTP 요청을 제공합니다.</p>
 * <p>Spring Security를 사용하는 프로젝트에서 JWT Filter 테스트에 사용합니다.</p>
 *
 * <p><strong>제공 기능:</strong></p>
 * <ul>
 *   <li>issueToken(username, roles): JWT 토큰 생성 (오버라이드 필수)</li>
 *   <li>인증된 HTTP 메서드: getWithAuth(), postWithAuth(), putWithAuth(), deleteWithAuth(), patchWithAuth()</li>
 * </ul>
 *
 * <p><strong>주의:</strong> issueToken() 메서드를 프로젝트의 JwtProvider로 구현해야 합니다.</p>
 * <p><strong>사용 예제:</strong> {@link com.aigateway.controlplane.examples.ExampleSecurityTest}</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class SecurityTestBase extends FilterTestBase {

    /**
     * JWT 토큰 생성을 위한 Provider (옵셔널)
     *
     * <p>동작 방식:</p>
     * - Spring Security가 있는 프로젝트: 자동으로 주입됨
     * - 실제 사용은 createToken() 메서드를 오버라이드해서 사용
     *
     * <p>주의:</p>
     * JwtTokenProvider 구현체가 프로젝트에 있어야 합니다.
     */
    @Autowired(required = false)
    protected Object jwtTokenProvider;

    // ========================================
    // JWT 토큰 생성 헬퍼 메서드
    // ========================================

    /**
     * JWT 토큰을 생성합니다.
     *
     * <p>⚠️ 이 메서드는 각 프로젝트에서 JwtProvider를 사용하여 오버라이드해야 합니다.</p>
     *
     * <p>오버라이드 예시:</p>
     * <pre>
     * {@code
     * @Override
     * protected String issueToken(String username, String... roles) {
     *     return jwtProvider.issueAccess(
     *         username,
     *         "test-domain",
     *         Arrays.asList(roles),
     *         UUID.randomUUID().toString(),
     *         3600L
     *     );
     * }
     * }
     * </pre>
     *
     * @param username 사용자 이름
     * @param roles 권한 목록 (예: "ROLE_USER", "ROLE_ADMIN")
     * @return JWT 토큰 문자열
     * @throws UnsupportedOperationException 오버라이드하지 않은 경우
     */
    protected String issueToken(String username, String... roles) {
        throw new UnsupportedOperationException(
            "issueToken() must be overridden with your project's JwtProvider implementation.\n" +
            "Example:\n" +
            "@Override\n" +
            "protected String issueToken(String username, String... roles) {\n" +
            "    return jwtProvider.issueAccess(username, \"test-domain\", Arrays.asList(roles), UUID.randomUUID().toString(), 3600L);\n" +
            "}"
        );
    }

    // ========================================
    // 인증된 HTTP 요청 헬퍼 메서드
    // ========================================

    /**
     * 인증된 GET 요청을 수행합니다 (기본 USER 토큰 사용).
     *
     * @param uri 요청 URI
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec getWithAuth(String uri) {
        return getWithAuth(uri, issueToken("testuser", "ROLE_USER"));
    }

    /**
     * 지정된 JWT 토큰으로 인증된 GET 요청을 수행합니다.
     *
     * @param uri 요청 URI
     * @param token JWT 토큰
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec getWithAuth(String uri, String token) {
        return webTestClient.get()
            .uri(uri)
            .header("Authorization", "Bearer " + token)
            .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
            .exchange();
    }

    /**
     * 인증된 POST 요청을 수행합니다 (기본 USER 토큰 사용).
     *
     * @param uri 요청 URI
     * @param body 요청 본문 객체
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec postWithAuth(String uri, Object body) {
        return postWithAuth(uri, body, issueToken("testuser", "ROLE_USER"));
    }

    /**
     * 지정된 JWT 토큰으로 인증된 POST 요청을 수행합니다.
     *
     * @param uri 요청 URI
     * @param body 요청 본문 객체
     * @param token JWT 토큰
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec postWithAuth(String uri, Object body, String token) {
        return webTestClient.post()
            .uri(uri)
            .header("Authorization", "Bearer " + token)
            .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
            .bodyValue(body)
            .exchange();
    }

    /**
     * 인증된 PUT 요청을 수행합니다 (기본 USER 토큰 사용).
     *
     * @param uri 요청 URI
     * @param body 요청 본문 객체
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec putWithAuth(String uri, Object body) {
        return putWithAuth(uri, body, issueToken("testuser", "ROLE_USER"));
    }

    /**
     * 지정된 JWT 토큰으로 인증된 PUT 요청을 수행합니다.
     *
     * @param uri 요청 URI
     * @param body 요청 본문 객체
     * @param token JWT 토큰
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec putWithAuth(String uri, Object body, String token) {
        return webTestClient.put()
            .uri(uri)
            .header("Authorization", "Bearer " + token)
            .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
            .bodyValue(body)
            .exchange();
    }

    /**
     * 인증된 DELETE 요청을 수행합니다 (기본 USER 토큰 사용).
     *
     * @param uri 요청 URI
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec deleteWithAuth(String uri) {
        return deleteWithAuth(uri, issueToken("testuser", "ROLE_USER"));
    }

    /**
     * 지정된 JWT 토큰으로 인증된 DELETE 요청을 수행합니다.
     *
     * @param uri 요청 URI
     * @param token JWT 토큰
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec deleteWithAuth(String uri, String token) {
        return webTestClient.delete()
            .uri(uri)
            .header("Authorization", "Bearer " + token)
            .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
            .exchange();
    }

    /**
     * 인증된 PATCH 요청을 수행합니다 (기본 USER 토큰 사용).
     *
     * @param uri 요청 URI
     * @param body 요청 본문 객체
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec patchWithAuth(String uri, Object body) {
        return patchWithAuth(uri, body, issueToken("testuser", "ROLE_USER"));
    }

    /**
     * 지정된 JWT 토큰으로 인증된 PATCH 요청을 수행합니다.
     *
     * @param uri 요청 URI
     * @param body 요청 본문 객체
     * @param token JWT 토큰
     * @return WebTestClient.ResponseSpec 응답 검증을 위한 객체
     */
    protected WebTestClient.ResponseSpec patchWithAuth(String uri, Object body, String token) {
        return webTestClient.patch()
            .uri(uri)
            .header("Authorization", "Bearer " + token)
            .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
            .bodyValue(body)
            .exchange();
    }
}
