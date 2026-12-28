package com.aigateway.controlplane.service;

import com.aigateway.controlplane.cache.CacheService;
import com.aigateway.controlplane.domain.dto.*;
import com.aigateway.controlplane.domain.entity.PromptDTO;
import com.aigateway.controlplane.enums.UserType;
import com.aigateway.controlplane.prompt.ConversationPromptTexts;
import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ServerErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PromptService {

    private final CacheService cacheService;

    /**
     * 사용자 입력에 프롬프트 적용
     * - admin 타입 프롬프트 → system prompt (최대 1개)
     * - portal 타입 프롬프트 → user prompt 맨 앞 (최대 1개)
     */
    public PromptResult applyPrompts(InBoundDTO inBoundDTO, String serviceName, UserContext userContext, AiServiceConfig aiServiceConfig) {
        try {
            if (inBoundDTO == null || serviceName == null || userContext == null || aiServiceConfig == null) {
                log.error("Invalid input for prompt application");
                throw new BizException(ServerErrorCode.PROMPT_APPLICATION_ERROR);
            }

            String userContent = inBoundDTO.getContent();

            List<PromptDetail> globalPrompts = aiServiceConfig.getAvailablePrompts().stream()
                    .filter(p -> UserType.admin.equals(p.getUserType()))
                    .collect(Collectors.toList());

            CacheService.State state = cacheService.current();
            UUID serviceId = aiServiceConfig.getServiceId();
            UUID userNo = UUID.fromString(userContext.getUserConfig().getUserNo());

            Set<UUID> servicePromptIds = state.promptSerivces().values().stream()
                    .filter(map -> serviceId.equals(map.getServiceId()))
                    .filter(map -> Boolean.FALSE.equals(map.getIsDeleted()))
                    .map(com.aigateway.controlplane.domain.entity.PromptServiceMapDTO::getPromptId)
                    .collect(Collectors.toSet());

            List<PromptDetail> userPrompts = state.promptById().values().stream()
                    .filter(prompt -> servicePromptIds.contains(prompt.getPromptId()))
                    .filter(prompt -> userNo.equals(prompt.getUserNo()))
                    .filter(prompt -> UserType.portal.equals(prompt.getUserType()))
                    .filter(prompt -> Boolean.FALSE.equals(prompt.getIsDeleted()))
                    .map(this::convertToPromptDetail)
                    .collect(Collectors.toList());

            PromptGroup promptGroup = PromptGroup.builder()
                    .adminPrompt(globalPrompts.stream().findFirst().orElse(null))
                    .userPrompt(userPrompts.stream().findFirst().orElse(null))
                    .build();

            return PromptResult.builder()
                    .fullSystemPrompt(buildSystemPrompt(promptGroup))
                    .fullUserPrompt(buildFinalContent(userContent, promptGroup))
                    .loggableSystemPrompt(buildSystemPrompt(promptGroup))
                    .loggableUserPrompt(buildFinalContent(userContent, promptGroup))
                    .build();

        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("❌ [PROMPT_ERROR] Failed to apply prompts: service={}, error={}", serviceName, e.getMessage());
            String originalContent = Objects.requireNonNull(inBoundDTO).getContent();
            return PromptResult.builder()
                    .fullUserPrompt(originalContent)
                    .fullSystemPrompt("")
                    .loggableUserPrompt(originalContent)
                    .loggableSystemPrompt("")
                    .build();
        }
    }

    /**
     * system prompt 조립 - admin 프롬프트만 사용
     */
    private String buildSystemPrompt(PromptGroup group) {
        if (group.adminPrompt == null) return "";
        return group.adminPrompt.getContent();
    }

    /**
     * user prompt 조립 - portal 프롬프트를 사용자 입력 앞에 삽입
     */
    private String buildFinalContent(String userContent, PromptGroup group) {
        StringBuilder sb = new StringBuilder();

        if (group.userPrompt != null) {
            sb.append(ConversationPromptTexts.USER_PROMPT_TAG).append("\n")
                    .append(group.userPrompt.getContent()).append("\n");
        }

        if (userContent != null && !userContent.isEmpty()) {
            sb.append(ConversationPromptTexts.USER_CONTENT_TAG).append("\n").append(userContent);
        }

        return sb.toString().trim();
    }

    private PromptDetail convertToPromptDetail(PromptDTO prompt) {
        return PromptDetail.builder()
                .promptId(prompt.getPromptId().toString())
                .promptName(prompt.getPromptName())
                .content(prompt.getContent())
                .userType(prompt.getUserType())
                .build();
    }

    @lombok.Builder
    private static class PromptGroup {
        private final PromptDetail adminPrompt;
        private final PromptDetail userPrompt;
    }
}
