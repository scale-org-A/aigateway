package com.aigateway.controlplane.service;

import com.aigateway.controlplane.domain.dto.QaCitationDTO;

import java.util.ArrayList;
import java.util.List;

import static com.aigateway.controlplane.prompt.ConversationPromptTexts.HISTORY_SYSTEM_GUIDANCE;
import static com.aigateway.controlplane.prompt.ConversationPromptTexts.QA_NO_CONTEXT_ANSWER;
import static com.aigateway.controlplane.prompt.ConversationPromptTexts.QA_ORPHAN_GUIDANCE;
import static com.aigateway.controlplane.prompt.ConversationPromptTexts.QA_SYSTEM_PROMPT;
import static com.aigateway.controlplane.prompt.ConversationPromptTexts.QA_WITH_CONTEXT_GUIDANCE;

final class QaPromptBuilder {

    private QaPromptBuilder() {}

    static boolean isNoContextAnswer(String answer) {
        if (answer == null) {
            return true;
        }
        String normalized = answer.strip().replaceAll("\\.+$", "").strip();
        String expected = QA_NO_CONTEXT_ANSWER.strip().replaceAll("\\.+$", "").strip();
        return normalized.equals(expected);
    }

    static String buildSystemPrompt(
            List<QaCitationDTO> citations,
            boolean includeOrphanGuidance,
            boolean includeHistoryGuidance
    ) {
        StringBuilder sb = new StringBuilder(QA_SYSTEM_PROMPT);
        if (citations != null && !citations.isEmpty()) {
            // 문서가 있으면: 문서 기반 답변을 먼저 강조하고, 정보 부족은 최후 수단으로만 안내
            sb.append(QA_WITH_CONTEXT_GUIDANCE);
            sb.append("\n\n### 제공된 문서 컨텍스트\n");
            sb.append(formatDocumentContext(citations));
            sb.append("""

                    ### 정보 부족 답변 (최후 수단)
                    위 문서에서 [현재 질문]에 대한 근거를 전혀 찾을 수 없을 때만 아래 문장을 **한 글자도 바꾸지 않고** 그대로 답하세요.
                    「%s」""".formatted(QA_NO_CONTEXT_ANSWER));
        } else {
            sb.append("\n\n### 검색된 문서 없음\n");
            sb.append("관련 문서를 찾지 못했습니다. 반드시 「").append(QA_NO_CONTEXT_ANSWER).append("」이라고만 답하세요.");
        }
        if (includeOrphanGuidance) {
            sb.append("\n\n").append(QA_ORPHAN_GUIDANCE.trim());
        }
        if (includeHistoryGuidance) {
            sb.append("\n\n").append(HISTORY_SYSTEM_GUIDANCE.trim());
        }
        return sb.toString();
    }

    private static String formatDocumentContext(List<QaCitationDTO> citations) {
        List<String> parts = new ArrayList<>();
        int i = 1;
        for (QaCitationDTO c : citations) {
            String snippet = c.getSnippet() == null ? "" : c.getSnippet().strip();
            if (!snippet.isBlank()) {
                parts.add("문서 " + i + ":\n" + snippet);
                i++;
            }
        }
        return String.join("\n\n", parts);
    }
}
