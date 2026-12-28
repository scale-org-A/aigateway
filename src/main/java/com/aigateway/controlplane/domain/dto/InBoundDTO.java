package com.aigateway.controlplane.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Gateway 공통 요청 DTO (클라이언트 → 게이트웨이)
 * 클라이언트는 최소한의 정보만 제공합니다.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InBoundDTO {

    private String modelCode;

    /**
     * modelCode 미지정 시 모델 선택 힌트.
     * 미지정 = 기존 라우팅({@code route}: 속도+비용 / 서비스 지정: priceLevel 최저).
     * {@code CHEAP} = priceLevel 최저(Graph RAG), {@code PREMIUM} = priceLevel 최고.
     * modelCode 가 있으면 무시된다.
     */
    private String modelPreference;

    /** 사용자 프롬프트 (필수) */
    private String content;

    /** 멀티모달 파일 첨부 */
    private List<Part> parts;

    /** 대화 세션 식별자 (필수) */
    private String sessionId;
    /** 사용자 메시지 식별자 (필수) */
    private String messageId;

    /** RAG QA 여부 — 클라이언트가 명시. true면 citations 기반 QA 파이프라인 사용 */
    private boolean ragQa;
    private List<QaCitationDTO> citations;

    /**
     * RAG 인덱싱 파이프라인(그래프 엔티티/관계 추출 등) 호출 여부.
     * true면 UAK 서비스 ACL을 생략하고 과금만 적용한다(임베딩과 동일).
     * 일반 chat/QA 클라이언트는 설정하지 않는다.
     */
    private boolean ragIndexing;

    /** 멀티모달용 이너클래스 */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Part {
        private String type;      // "image" | "file" | "document"
        private String base64;    // base64 인코딩된 파일 데이터
        private String mimeType;  // 클라이언트 제공 MIME 타입 (힌트용, 실제 타입은 base64로 감지)
    }
}
