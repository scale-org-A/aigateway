package com.aigateway.controlplane.domain.entity;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.aigateway.controlplane.enums.UserType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 프롬프트 Redis 저장용 DTO
 *
 * Redis 키 :
 * - prompt:base:{promptId}
 *
 * 데이터 변경 시 → Redis 업데이트 및 Pub/Sub 발행 필요
 * - Channel: "config:refresh"
 * - Message: "CREATE:prompt:{promptId}" / "UPDATE:prompt:{promptId}" / "DELETE:prompt:{promptId}"
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromptDTO implements Serializable {

    private UUID promptId;

    /** 프롬프트명 */
    private String promptName;

    /** 설명 */
    private String description;

    /** 프롬프트 내용 */
    private String content;

    /** 삭제 여부 */
    private Boolean isDeleted;
    /** 소유자 */
    @JsonProperty("userId")
    private UUID userNo;

    /** 유저 타입 */
    UserType userType;


    /** DB 생성/수정 시간 */
    private Instant createdAt;
    private Instant updatedAt;
}