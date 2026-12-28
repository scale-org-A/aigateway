package com.aigateway.controlplane.domain.openai.chat.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * OpenAI Chat Message
 * 대화 메시지 단위
 *
 * @see <a href="https://platform.openai.com/docs/api-reference/chat/create#chat-create-messages">Message Object</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {
    private String role;        // "system", "user", "assistant"
    private Object content;     // String (텍스트) 또는 List<Map<String,Object>> (멀티모달)
}