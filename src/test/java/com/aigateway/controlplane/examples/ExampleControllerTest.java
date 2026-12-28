package com.aigateway.controlplane.examples;

import com.aigateway.controlplane.base.ControllerTestBase;
import com.aigateway.controlplane.controller.TestController;
import com.aigateway.controlplane.dto.TestJoinRequestDTO;
import com.aigateway.controlplane.dto.TestUpdateRequestDTO;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;

import java.util.Map;

/**
 * Controller 테스트 - 회원 관리 CRUD 예제
 * 이 클래스는 ControllerTestBase를 활용한 REST API 테스트 예제입니다.
 * 테스트 패턴
 * - 객체 방식으로 Request/Response 처리
 * - Given-When-Then 패턴 적용
 * - DTO 클래스 활용
 */
@Disabled("WebMVC 프로젝트 공유용 예제")
@WebMvcTest(TestController.class)
@AutoConfigureWebTestClient
@DisplayName("회원 관리 API 테스트")
class ExampleControllerTest extends ControllerTestBase {

    // ========================================
    // GET - 조회
    // ========================================

    @Test
    @DisplayName("GET /api/members/{id} - 회원 단건 조회")
    void 회원조회_정상(){
        // When & Then: 1번 회원 조회
        get("/api/members/1")
                .expectStatus().isOk() // ← HTTP 헤더 검증
                .expectBody() //응답 바디 검증
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.username").exists()
                .jsonPath("$.email").exists();
    }

    @Test
    @DisplayName("GET /api/members - 회원 목록 조회")
    void 회원목록조회_정상(){
        // When & Then: 전체 회원 조회
        get("/api/members")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$").isArray();
    }

    @Test
    @DisplayName("GET /api/members/{id} - 존재하지 않는 회원")
    void 회원조회_실패_존재하지않음(){
        // When & Then: 999번 회원 조회 (없음)
        get("/api/members/999")
                .expectStatus().isNotFound();
    }

    // ========================================
    // POST - 생성 (회원 가입)
    // ========================================

    @Test
    @DisplayName("POST /api/members - 회원가입 성공")
    void 회원가입_정상(){
        // Given: 회원가입 요청 객체 준비
        TestJoinRequestDTO request = new TestJoinRequestDTO(
                "testuser",
                "test@example.com",
                "password123"
        );

        // When & Then: POST 요청 + 검증
        post("/api/members", request)
                .expectStatus().isCreated()  // 201 Created
                .expectBody()
                .jsonPath("$.username").isEqualTo("testuser")
                .jsonPath("$.email").isEqualTo("test@example.com");
    }

    @Test
    @DisplayName("POST /api/members - 중복 이메일로 가입 실패")
    void 회원가입_실패_중복이메일(){
        // Given: 중복된 이메일로 가입 시도
        TestJoinRequestDTO request = new TestJoinRequestDTO(
                "newuser",
                "duplicate@example.com",  // 이미 존재하는 이메일
                "password123"
        );

        // When & Then
        post("/api/members", request)
                .expectStatus().isBadRequest()  // 400 Bad Request
                .expectBody()
                .jsonPath("$.error").isEqualTo("DUPLICATE_EMAIL");
    }

    @Test
    @DisplayName("POST /api/members - 필수 필드 누락")
    void 회원가입_실패_필수필드누락(){
        // Given: username 없이 요청 (Map 사용)
        Map<String, Object> incompleteRequest = Map.of(
                "email", "test@example.com",
                "password", "password123"
                // username 누락!
        );

        // When & Then
        post("/api/members", incompleteRequest)
                .expectStatus().isBadRequest();
    }

    // ========================================
    // PUT - 전체 수정
    // ========================================

    @Test
    @DisplayName("PUT /api/members/{id} - 회원정보 전체 수정")
    void 회원정보수정_정상(){
        // Given: 수정할 정보 객체 준비
        TestUpdateRequestDTO request = new TestUpdateRequestDTO(
                "updatedUser",
                "updated@example.com",
                "newPassword456"
        );

        // When & Then: 1번 회원 정보 수정
        put("/api/members/1", request)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.username").isEqualTo("updatedUser")
                .jsonPath("$.email").isEqualTo("updated@example.com");
    }

    @Test
    @DisplayName("PUT /api/members/{id} - 존재하지 않는 회원 수정")
    void 회원정보수정_실패_존재하지않음(){
        // Given
        TestUpdateRequestDTO request = new TestUpdateRequestDTO(
                "updatedUser",
                "updated@example.com",
                "newPassword456"
        );

        // When & Then: 999번 회원 수정 (없음)
        put("/api/members/999", request)
                .expectStatus().isNotFound();
    }

    // ========================================
    // PATCH - 부분 수정
    // ========================================

    @Test
    @DisplayName("PATCH /api/members/{id} - 이메일만 수정")
    void 회원정보부분수정_정상(){
        // Given: 이메일만 수정 (Map 사용 - 부분 수정에 유용)
        Map<String, Object> patchRequest = Map.of(
                "email", "newemail@example.com"
        );

        // When & Then: 1번 회원의 이메일만 변경
        patch("/api/members/1", patchRequest)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.email").isEqualTo("newemail@example.com");
    }

    // ========================================
    // 소프트 딜리트 (회원 탈퇴)
    // ========================================

    @Test
    @DisplayName("PATCH /api/members/{id}/delete - 회원 탈퇴 (소프트 딜리트)")
    void 회원탈퇴_정상(){
        // When & Then: 1번 회원 논리적 삭제
        patch("/api/members/1/delete", Map.of())  // 빈 바디 또는 deletedAt 전달
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.deletedAt").exists()  // 삭제 시간 기록됨
                .jsonPath("$.status").isEqualTo("DELETED");  // 상태 변경
    }

    @Test
    @DisplayName("PATCH /api/members/{id}/delete - 존재하지 않는 회원 삭제")
    void 회원탈퇴_실패_존재하지않음(){
        // When & Then
        patch("/api/members/999/delete", Map.of())
                .expectStatus().isNotFound();
    }

    @Test
    @DisplayName("GET /api/members/{id} - 삭제된 회원 조회 실패")
    void 삭제된회원조회_실패(){
        // Given: 먼저 회원 삭제 (소프트 딜리트)
        patch("/api/members/1/delete", Map.of());

        // When & Then: 삭제된 회원 조회 시 404 또는 DELETED 상태
        get("/api/members/1")
                .expectStatus().isNotFound();  // 또는 200 + status: DELETED
    }

    @Test
    @DisplayName("PATCH /api/members/{id}/restore - 삭제된 회원 복구")
    void 삭제된회원복구_정상(){
        // Given: 먼저 회원 삭제
        patch("/api/members/1/delete", Map.of());

        // When: 복구 요청
        patch("/api/members/1/restore", Map.of())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.deletedAt").doesNotExist()  // 삭제 시간 제거됨
                .jsonPath("$.status").isEqualTo("ACTIVE");  // 활성 상태로 복구

        // Then: 다시 조회 가능
        get("/api/members/1")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1);
    }
}
