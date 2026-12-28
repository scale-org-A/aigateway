package com.aigateway.controlplane.examples;

import com.aigateway.controlplane.base.FilterTestBase;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * FilterTestBase 사용 예제
 *
 * <p>이 클래스는 FilterTestBase의 사용법을 보여주는 예제이며,
 * 동시에 FilterTestBase가 정상 동작하는지 검증합니다.</p>
 *
 * <h3>사용 방법</h3>
 * <ol>
 *   <li>FilterTestBase를 상속받는다</li>
 *   <li>@SpringBootTest 어노테이션 추가 (이미 FilterTestBase에 있음)</li>
 *   <li>get(), post() 등 헬퍼 메서드 사용</li>
 *   <li>Filter 동작 검증</li>
 * </ol>
 *
 * <h3>특징</h3>
 * <ul>
 *   <li>전체 Spring Context 로드 (실제 서버 환경)</li>
 *   <li>Filter Chain이 실제로 동작</li>
 *   <li>통합 테스트 성격</li>
 *   <li>ControllerTestBase보다 느리지만 더 정확</li>
 * </ul>
 *
 * <h3>주의사항</h3>
 * <ul>
 *   <li>실행 속도가 느림 (Spring 전체 로드: 5~10초)</li>
 *   <li>Filter가 실제로 동작하므로 Filter 테스트에 적합</li>
 *   <li>Controller 로직만 테스트하려면 ControllerTestBase 사용 권장</li>
 * </ul>
 */
@Disabled("샘플용 코드")
@DisplayName("FilterTestBase 사용 예제")
class ExampleFilterTest extends FilterTestBase {

    @Test
    @DisplayName("GET 요청 - HealthController 테스트")
    void GET_요청() {
        // When & Then: FilterTestBase의 get() 사용
        get("/api/health")
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.status").isEqualTo("UP")
            .jsonPath("$.service").isEqualTo("gateway-backend")
            .jsonPath("$.timestamp").exists();
    }

    @Test
    @DisplayName("GET 요청 - ping 엔드포인트")
    void GET_ping() {
        // When & Then: 간단한 GET 요청
        get("/api/health/ping")
            .expectStatus().isOk()
            .expectBody(String.class)
            .isEqualTo("pong");
    }

    @Test
    @Disabled
    @DisplayName("DELETE 요청 예제")
    void DELETE_요청() {
        // When & Then: FilterTestBase의 delete() 사용
        // 주의: 실제 DELETE 엔드포인트가 없으면 404/405
        // 이는 예제이므로 실제 프로젝트에 맞게 수정 필요
        delete("/api/nonexistent")
            .expectStatus().is4xxClientError();
    }

    @Test
    @DisplayName("JSON 유틸리티 - toJson")
    void JSON_직렬화() throws Exception {
        // Given
        TestDto dto = new TestDto("test", 123);

        // When: 객체 → JSON
        String json = toJson(dto);

        // Then: JSON 문자열 확인
        assertThat(json).contains("\"name\":\"test\"");
        assertThat(json).contains("\"value\":123");
    }

    @Test
    @DisplayName("JSON 유틸리티 - fromJson")
    void JSON_역직렬화() throws Exception {
        // Given
        String json = "{\"name\":\"test\",\"value\":123}";

        // When: JSON → 객체
        TestDto result = fromJson(json, TestDto.class);

        // Then: 역직렬화 확인
        assertThat(result.getName()).isEqualTo("test");
        assertThat(result.getValue()).isEqualTo(123);
    }

    @Test
    @DisplayName("JSON 유틸리티 - 왕복 변환")
    void JSON_왕복_변환() throws Exception {
        // Given
        TestDto original = new TestDto("roundtrip", 999);

        // When: 객체 → JSON → 객체
        String json = toJson(original);
        TestDto result = fromJson(json, TestDto.class);

        // Then: 값 동일
        assertThat(result.getName()).isEqualTo(original.getName());
        assertThat(result.getValue()).isEqualTo(original.getValue());
    }

    @Test
    @DisplayName("복잡한 객체 JSON 변환")
    void 복잡한_객체_JSON_변환() throws Exception {
        // Given: Map 객체
        Map<String, Object> complex = Map.of(
            "string", "value",
            "number", 123,
            "boolean", true
        );

        // When
        String json = toJson(complex);

        // Then
        assertThat(json).contains("\"string\":\"value\"");
        assertThat(json).contains("\"number\":123");
        assertThat(json).contains("\"boolean\":true");
    }

    // ========================================
    // 테스트용 DTO 클래스
    // ========================================

    static class TestDto {
        private String name;
        private int value;

        public TestDto() {}

        public TestDto(String name, int value) {
            this.name = name;
            this.value = value;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getValue() { return value; }
        public void setValue(int value) { this.value = value; }
    }
}
