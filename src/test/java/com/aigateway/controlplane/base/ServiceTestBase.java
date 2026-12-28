package com.aigateway.controlplane.base;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Service 로직 테스트를 위한 베이스 클래스
 *
 * 사용법:
 * <pre>
 * {@code
 * class MyServiceTest extends ServiceTestBase {
 *     @Mock
 *     private MyDependency dependency;
 *
 *     @InjectMocks
 *     private MyService service;
 *
 *     @Test
 *     void testSomething() {
 *         // 테스트 코드
 *     }
 * }
 * }
 * </pre>
 *
 * 특징:
 * - Mockito 자동 설정
 * - 공통 setup/teardown 제공
 * - 경량 테스트 (Spring Context 없음)
 */
@ExtendWith(MockitoExtension.class)
public abstract class ServiceTestBase {

    /**
     * 각 테스트 실행 전 공통 설정
     * 자식 클래스에서 오버라이드 가능
     */
    @BeforeEach
    protected void setUp() {
        // 자식 클래스에서 필요 시 오버라이드
    }

    /**
     * 각 테스트 실행 후 공통 정리
     * 자식 클래스에서 오버라이드 가능
     */
    @AfterEach
    protected void tearDown() {
        // 자식 클래스에서 필요 시 오버라이드
    }
}