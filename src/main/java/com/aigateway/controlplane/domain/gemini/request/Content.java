package com.aigateway.controlplane.domain.gemini.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Gemini API - Content 객체
 * 대화의 한 턴을 나타냄
 *
 * @see <a href="https://ai.google.dev/api/rest/v1/Content">Content Reference</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Content {
    private List<Part> parts;                   // 텍스트, 이미지 등 콘텐츠 조각
    private String role;                        // "user" 또는 "model"
}
