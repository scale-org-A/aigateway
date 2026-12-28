package com.aigateway.controlplane.service;

import com.aigateway.controlplane.client.LangchainClient;

import java.util.ArrayList;
import java.util.List;

import static com.aigateway.controlplane.prompt.ConversationPromptTexts.CURRENT_QUESTION_HEADER;
import static com.aigateway.controlplane.prompt.ConversationPromptTexts.CURRENT_QUESTION_PREAMBLE;
import static com.aigateway.controlplane.prompt.ConversationPromptTexts.HISTORY_SECTION_HEADER;
import static com.aigateway.controlplane.prompt.ConversationPromptTexts.HISTORY_SECTION_PREAMBLE;
import static com.aigateway.controlplane.prompt.ConversationPromptTexts.HISTORY_SYSTEM_GUIDANCE;
import static com.aigateway.controlplane.prompt.ConversationPromptTexts.ORPHAN_SECTION_HEADER;
import static com.aigateway.controlplane.prompt.ConversationPromptTexts.ORPHAN_SECTION_PREAMBLE;

final class QaContentBuilder {

    private QaContentBuilder() {}

    static boolean hasConversationHistory(
            List<LangchainClient.ConversationMessage> pairMessages,
            List<LangchainClient.ConversationQuestion> orphanQuestions
    ) {
        return hasPairHistory(pairMessages) || hasOrphanQuestions(orphanQuestions);
    }

    static boolean hasPairHistory(List<LangchainClient.ConversationMessage> pairMessages) {
        return pairMessages != null && !pairMessages.isEmpty();
    }

    static boolean hasOrphanQuestions(List<LangchainClient.ConversationQuestion> orphanQuestions) {
        if (orphanQuestions == null || orphanQuestions.isEmpty()) {
            return false;
        }
        for (LangchainClient.ConversationQuestion q : orphanQuestions) {
            if (q != null && !safe(q.getContent()).isBlank()) {
                return true;
            }
        }
        return false;
    }

    static String appendHistoryGuidanceToSystem(String systemPrompt) {
        String guidance = HISTORY_SYSTEM_GUIDANCE.trim();
        if (systemPrompt == null || systemPrompt.isBlank()) {
            return guidance;
        }
        return systemPrompt.strip() + "\n\n" + guidance;
    }

    static String buildUserPrompt(
            String currentQuestion,
            List<LangchainClient.ConversationMessage> pairMessages,
            List<LangchainClient.ConversationQuestion> orphanQuestions
    ) {
        StringBuilder blocks = new StringBuilder();
        if (hasOrphanQuestions(orphanQuestions)) {
            blocks.append(ORPHAN_SECTION_HEADER).append('\n');
            blocks.append(ORPHAN_SECTION_PREAMBLE);
            for (LangchainClient.ConversationQuestion q : orphanQuestions) {
                String text = safe(q == null ? null : q.getContent());
                if (!text.isBlank()) {
                    blocks.append("User: ").append(text).append("\n\n");
                }
            }
        }

        List<Turn> turns = groupIntoTurns(pairMessages);
        if (!turns.isEmpty()) {
            blocks.append(HISTORY_SECTION_HEADER).append('\n');
            blocks.append(HISTORY_SECTION_PREAMBLE);
            int turnNum = 1;
            for (Turn turn : turns) {
                blocks.append("--- 턴 ").append(turnNum++).append(" ---\n");
                blocks.append("User: ").append(turn.user()).append('\n');
                blocks.append("Assistant: ").append(turn.assistant()).append("\n\n");
            }
        }

        blocks.append(CURRENT_QUESTION_HEADER).append('\n');
        blocks.append(CURRENT_QUESTION_PREAMBLE);
        blocks.append("User:\n").append(safe(currentQuestion));
        return blocks.toString().trim();
    }

    private static List<Turn> groupIntoTurns(List<LangchainClient.ConversationMessage> pairMessages) {
        List<Turn> turns = new ArrayList<>();
        if (pairMessages == null || pairMessages.isEmpty()) {
            return turns;
        }

        String pendingUser = null;
        for (LangchainClient.ConversationMessage msg : pairMessages) {
            if (msg == null) {
                continue;
            }
            String text = safe(msg.getContent());
            if (text.isBlank()) {
                continue;
            }
            if ("user".equalsIgnoreCase(msg.getRole())) {
                pendingUser = text;
            } else if ("assistant".equalsIgnoreCase(msg.getRole()) && pendingUser != null) {
                turns.add(new Turn(pendingUser, text));
                pendingUser = null;
            }
        }
        return turns;
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private record Turn(String user, String assistant) {}
}
