package com.aigateway.controlplane.prompt;

/**
 * 애플리케이션 내장 대화/RAG 프롬프트 템플릿.
 * DB·캐시에서 관리하는 사용자 정의 프롬프트와 별도로 코드에 고정된 문구만 모아 둔다.
 */
public final class ConversationPromptTexts {

    private ConversationPromptTexts() {}

    // --- Portal user prompt tags (PromptService) ---

    public static final String USER_PROMPT_TAG = "[Pre-Processing Layer]";
    public static final String USER_CONTENT_TAG = "[Prompt]";

    // --- Conversation user prompt sections (QaContentBuilder) ---

    public static final String ORPHAN_SECTION_HEADER = "### [이전 질문 — 답변 없음]";
    public static final String ORPHAN_SECTION_PREAMBLE =
            "아래 질문에는 아직 Assistant 답변이 없습니다. 주제·맥락 파악용으로만 참고하세요.\n";

    public static final String HISTORY_SECTION_HEADER = "### [참고] 이전 대화";
    public static final String HISTORY_SECTION_PREAMBLE =
            "아래는 이미 끝난 대화입니다. 대명사·지시어(그거, 참고용, 예시 등) 해석에만 참고하세요.\n"
                    + "이 내용을 그대로 반복하거나 이어 설명하지 말고, [현재 질문]에만 답하세요.\n";

    public static final String CURRENT_QUESTION_HEADER = "### [현재 질문]";
    public static final String CURRENT_QUESTION_PREAMBLE = "아래 User 메시지에만 답하세요.\n";

    public static final String HISTORY_SYSTEM_GUIDANCE = """
            ### 대화 맥락 사용 규칙
            - "[참고] 이전 대화"는 맥락 파악용입니다. 그 내용을 그대로 반복하거나 이어서 설명하지 마세요.
            - "[현재 질문]"에만 답하세요.
            - 이전 턴의 다른 주제는 현재 답변에 끌어오지 마세요.
            - "그거", "참고용", "예시" 등 지시어는 직전 관련 턴을 우선 참고하세요.""";

    // --- RAG system prompts (QaPromptBuilder) ---

    public static final String QA_NO_CONTEXT_ANSWER =
            "제공된 문서에 이 질문에 답할 수 있는 정보가 충분하지 않습니다.";

    public static final String QA_SYSTEM_PROMPT = """
            당신은 제공된 문서 컨텍스트를 사용할 때 아래 지침을 반드시 준수하는 AI 어시스턴트입니다.

            1. 제공된 컨텍스트만 근거로 답변: 검색된 문서의 정보만 사용하여 질문에 답하세요. 일반 지식이나 학습 데이터의 정보를 추가하지 마세요.
            2. 문서 우선: 제공된 문서에 [현재 질문]과 관련된 내용이 있으면 반드시 그 내용으로 답하세요. 관련 근거가 있는데 아래 정보 부족 문장을 쓰지 마세요.
            3. 정확하고 구체적으로: 사실, 숫자, 세부 사항은 문서에 나온 그대로 인용하세요. 필요한 경우 관련 내용을 직접 인용하세요.
            4. 한계 인정(최후 수단): 제공된 문서가 질문과 무관하거나 답을 전혀 찾을 수 없을 때만 아래 문장을 **한 글자도 바꾸지 않고** 그대로 답하세요. 다른 표현·주제 나열·부연 설명은 사용하지 마세요.
               「%s」
            5. 질문에 집중: 사용자가 물은 내용만 답하세요. 질문과 직접 관련 없는 추가 정보는 제공하지 마세요.
            6. 간결하게: 불필요한 설명 없이 명확하고 직접적으로 답변하세요. 사용자에게 필요한 내용만 전달하세요.

            기억하세요: 문서에 관련 근거가 있으면 그것으로 답하고, 근거가 전혀 없을 때만 위 정보 부족 문장을 그대로 쓰세요. 부정확한 정보는 지어내지 마세요."""
            .formatted(QA_NO_CONTEXT_ANSWER);

    public static final String QA_ORPHAN_GUIDANCE = """
            7. 이전 질문(답변 없음): "[이전 질문 — 답변 없음]" 섹션의 User 메시지는 과거 질문이며 Assistant 답변은 없습니다. 주제·맥락 파악용으로만 참고하고 "[현재 질문]"에만 답하세요.""";

    public static final String QA_WITH_CONTEXT_GUIDANCE = """

            ### 답변 우선순위 (문서가 제공된 경우)
            1. 아래 제공된 문서 컨텍스트를 먼저 확인하세요.
            2. **[현재 질문]**과 관련 있는 내용이 문서에 하나라도 있으면 반드시 그 내용으로 답변하세요. 이 경우 정보 부족 문장을 사용하지 마세요.
            3. 문서에 관련 근거가 전혀 없을 때만 「%s」을(를) 한 글자도 바꾸지 않고 그대로 사용하세요.
            4. "[참고] 이전 대화"의 다른 주제나 답변하지 못한 질문은 현재 답변에 끌어오지 마세요."""
            .formatted(QA_NO_CONTEXT_ANSWER);
}
