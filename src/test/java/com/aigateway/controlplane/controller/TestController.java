package com.aigateway.controlplane.controller;

import com.aigateway.controlplane.dto.TestJoinRequestDTO;
import com.aigateway.controlplane.dto.TestUpdateRequestDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 회원 관리 테스트용 Controller
 * ControllerTestBase 사용법을 보여주기 위한 예제
 *
 * 주의: 이 클래스는 테스트 예제용입니다. 실제 프로덕션에서는 사용하지 마세요.
 */
@RestController
@RequestMapping("/api/members")
public class TestController {

    // 예제용 인메모리 저장소
    private final Map<Long, MemberResponse> memberStore = new ConcurrentHashMap<>();
    private Long idCounter = 1L;

    // ========================================
    // GET - 조회
    // ========================================

    /**
     * GET /api/members - 회원 목록 조회
     */
    @GetMapping
    public ResponseEntity<Map<Long, MemberResponse>> getAllMembers() {
        return ResponseEntity.ok(memberStore);
    }

    /**
     * GET /api/members/{id} - 회원 단건 조회
     */
    @GetMapping("/{id}")
    public ResponseEntity<MemberResponse> getMember(@PathVariable Long id) {
        MemberResponse member = memberStore.get(id);

        // 삭제된 회원은 조회 불가
        if (member == null || "DELETED".equals(member.getStatus())) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(member);
    }

    // ========================================
    // POST - 생성
    // ========================================

    /**
     * POST /api/members - 회원 가입
     */
    @PostMapping
    public ResponseEntity<MemberResponse> createMember(@RequestBody TestJoinRequestDTO request) {
        // 중복 이메일 체크
        boolean isDuplicate = memberStore.values().stream()
                .anyMatch(m -> m.getEmail().equals(request.getEmail()));

        if (isDuplicate) {
            return ResponseEntity.badRequest().build();
        }

        MemberResponse member = new MemberResponse(
                idCounter++,
                request.getUsername(),
                request.getEmail(),
                "ACTIVE",
                null,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        memberStore.put(member.getId(), member);
        return ResponseEntity.status(HttpStatus.CREATED).body(member);
    }

    // ========================================
    // PUT - 전체 수정
    // ========================================

    /**
     * PUT /api/members/{id} - 회원 정보 전체 수정
     */
    @PutMapping("/{id}")
    public ResponseEntity<MemberResponse> updateMember(
            @PathVariable Long id,
            @RequestBody TestUpdateRequestDTO request) {

        MemberResponse existingMember = memberStore.get(id);
        if (existingMember == null) {
            return ResponseEntity.notFound().build();
        }

        MemberResponse updatedMember = new MemberResponse(
                id,
                request.getUsername(),
                request.getEmail(),
                existingMember.getStatus(),
                existingMember.getDeletedAt(),
                existingMember.getCreatedAt(),
                LocalDateTime.now()
        );

        memberStore.put(id, updatedMember);
        return ResponseEntity.ok(updatedMember);
    }

    // ========================================
    // PATCH - 부분 수정
    // ========================================

    /**
     * PATCH /api/members/{id} - 회원 정보 부분 수정
     */
    @PatchMapping("/{id}")
    public ResponseEntity<MemberResponse> patchMember(
            @PathVariable Long id,
            @RequestBody Map<String, Object> updates) {

        MemberResponse member = memberStore.get(id);
        if (member == null) {
            return ResponseEntity.notFound().build();
        }

        // 부분 수정
        if (updates.containsKey("username")) {
            member.setUsername((String) updates.get("username"));
        }
        if (updates.containsKey("email")) {
            member.setEmail((String) updates.get("email"));
        }
        member.setUpdatedAt(LocalDateTime.now());

        return ResponseEntity.ok(member);
    }

    /**
     * PATCH /api/members/{id}/delete - 소프트 딜리트
     */
    @PatchMapping("/{id}/delete")
    public ResponseEntity<MemberResponse> deleteMember(@PathVariable Long id) {
        MemberResponse member = memberStore.get(id);
        if (member == null) {
            return ResponseEntity.notFound().build();
        }

        member.setStatus("DELETED");
        member.setDeletedAt(LocalDateTime.now());
        member.setUpdatedAt(LocalDateTime.now());

        return ResponseEntity.ok(member);
    }

    /**
     * PATCH /api/members/{id}/restore - 삭제 복구
     */
    @PatchMapping("/{id}/restore")
    public ResponseEntity<MemberResponse> restoreMember(@PathVariable Long id) {
        MemberResponse member = memberStore.get(id);
        if (member == null) {
            return ResponseEntity.notFound().build();
        }

        member.setStatus("ACTIVE");
        member.setDeletedAt(null);
        member.setUpdatedAt(LocalDateTime.now());

        return ResponseEntity.ok(member);
    }

    // ========================================
    // Response DTO
    // ========================================

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemberResponse {
        private Long id;
        private String username;
        private String email;
        private String status;         // ACTIVE, DELETED
        private LocalDateTime deletedAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }
}
