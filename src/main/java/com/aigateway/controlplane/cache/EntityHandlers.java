package com.aigateway.controlplane.cache;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.aigateway.controlplane.domain.entity.AiApiKeyDTO;
import com.aigateway.controlplane.domain.entity.AiModelDTO;
import com.aigateway.controlplane.domain.entity.AiServiceDTO;
import com.aigateway.controlplane.domain.entity.PromptDTO;
import com.aigateway.controlplane.domain.entity.PromptServiceMapDTO;
import com.aigateway.controlplane.domain.entity.UserAccessKeyDTO;
import com.aigateway.controlplane.domain.entity.UserAccessKeyScopeDTO;
import com.aigateway.controlplane.domain.entity.WebClientConfigDTO;
import com.aigateway.controlplane.redis.repository.RedisRepository;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

/**
 * Entity별 업데이트 핸들러 모음
 */
@Component
@RequiredArgsConstructor
public class EntityHandlers {

    private final RedisRepository repository;

    // ========== AiService Handler ==========
    public class AiServiceHandler implements EntityUpdateHandler<AiServiceDTO> {
        @Override
        public Mono<AiServiceDTO> fetchById(String id) {
            return repository.findAiServiceById(id);
        }

        @Override
        public CacheService.State updateState(CacheService.State old, UUID id, AiServiceDTO dto) {
            Map<UUID, AiServiceDTO> byId = new HashMap<>(old.aiServiceById());
            Map<String, AiServiceDTO> byName = new HashMap<>(old.aiServiceByName());
            byId.put(id, dto);
            byName.put(dto.getServiceName().toLowerCase(), dto);

            return old.toBuilder()
                    .aiServiceByName(byName)
                    .aiServiceById(byId)
                    .build();
        }

        @Override
        public CacheService.State deleteFromState(CacheService.State old, UUID id) {
            Map<UUID, AiServiceDTO> byId = new HashMap<>(old.aiServiceById());
            Map<String, AiServiceDTO> byName = new HashMap<>(old.aiServiceByName());
            AiServiceDTO removed = byId.remove(id);
            if (removed != null) {
                byName.remove(removed.getServiceName().toLowerCase());
            }

            return old.toBuilder()
                    .aiServiceByName(byName)
                    .aiServiceById(byId)
                    .build();
        }
    }

    // ========== AiModel Handler ==========
    public class AiModelHandler implements EntityUpdateHandler<AiModelDTO> {
        @Override
        public Mono<AiModelDTO> fetchById(String id) {
            return repository.findAiModelById(id);
        }

        @Override
        public CacheService.State updateState(CacheService.State old, UUID id, AiModelDTO dto) {
            Map<UUID, AiModelDTO> map = new HashMap<>(old.aiModelById());
            map.put(id, dto);
            return old.toBuilder()
                    .aiModelById(map)
                    .build();
        }

        @Override
        public CacheService.State deleteFromState(CacheService.State old, UUID id) {
            Map<UUID, AiModelDTO> map = new HashMap<>(old.aiModelById());
            map.remove(id);
            return old.toBuilder()
                    .aiModelById(map)
                    .build();
        }
    }

    // ========== ApiKey Handler ==========
    public class ApiKeyHandler implements EntityUpdateHandler<AiApiKeyDTO> {
        @Override
        public Mono<AiApiKeyDTO> fetchById(String id) {
            return repository.findAiApiKeyById(id);
        }

        @Override
        public CacheService.State updateState(CacheService.State old, UUID id, AiApiKeyDTO dto) {
            Map<UUID, AiApiKeyDTO> map = new HashMap<>(old.aiApiKeyById());
            map.put(id, dto);
            return old.toBuilder()
                    .aiApiKeyById(map)
                    .build();
        }

        @Override
        public CacheService.State deleteFromState(CacheService.State old, UUID id) {
            Map<UUID, AiApiKeyDTO> map = new HashMap<>(old.aiApiKeyById());
            map.remove(id);
            return old.toBuilder()
                    .aiApiKeyById(map)
                    .build();
        }
    }

    // ========== UserAccessKey Handler ==========
    public class UserAccessKeyHandler implements EntityUpdateHandler<UserAccessKeyDTO> {
        @Override
        public Mono<UserAccessKeyDTO> fetchById(String id) {
            return repository.findUserAccessKeyById(id);
        }

        @Override
        public CacheService.State updateState(CacheService.State old, UUID id, UserAccessKeyDTO dto) {
            Map<UUID, UserAccessKeyDTO> byId = new HashMap<>(old.userAccessKeyById());
            Map<String, UserAccessKeyDTO> byKey = new HashMap<>(old.userAccessKeyByUakKey());
            byId.put(id, dto);
            byKey.put(dto.getUakId().toString(), dto);

            return old.toBuilder()
                    .userAccessKeyById(byId)
                    .userAccessKeyByUakKey(byKey)
                    .build();
        }

        @Override
        public CacheService.State deleteFromState(CacheService.State old, UUID id) {
            Map<UUID, UserAccessKeyDTO> byId = new HashMap<>(old.userAccessKeyById());
            Map<String, UserAccessKeyDTO> byKey = new HashMap<>(old.userAccessKeyByUakKey());
            UserAccessKeyDTO removed = byId.remove(id);
            if (removed != null) {
                byKey.remove(removed.getUakId().toString());
            }

            return old.toBuilder()
                    .userAccessKeyById(byId)
                    .userAccessKeyByUakKey(byKey)
                    .build();
        }
    }

    // ========== UserAccessKeyScope Handler ==========
    public class UserAccessKeyScopeHandler implements EntityUpdateHandler<UserAccessKeyScopeDTO> {
        @Override
        public Mono<UserAccessKeyScopeDTO> fetchById(String id) {
            return repository.findUserAccessKeyScopeById(id);
        }

        @Override
        public CacheService.State updateState(CacheService.State old, UUID id, UserAccessKeyScopeDTO dto) {
            Map<UUID, UserAccessKeyScopeDTO> map = new HashMap<>(old.uakScopeById());
            map.put(id, dto);
            return old.toBuilder()
                    .uakScopeById(map)
                    .build();
        }

        @Override
        public CacheService.State deleteFromState(CacheService.State old, UUID id) {
            Map<UUID, UserAccessKeyScopeDTO> map = new HashMap<>(old.uakScopeById());
            map.remove(id);
            return old.toBuilder()
                    .uakScopeById(map)
                    .build();
        }
    }

    // ========== Prompt Handler ==========
    public class PromptHandler implements EntityUpdateHandler<PromptDTO> {
        @Override
        public Mono<PromptDTO> fetchById(String id) {
            return repository.findPromptById(id);
        }

        @Override
        public CacheService.State updateState(CacheService.State old, UUID id, PromptDTO dto) {
            Map<UUID, PromptDTO> map = new HashMap<>(old.promptById());
            map.put(id, dto);
            return old.toBuilder()
                    .promptById(map)
                    .build();
        }

        @Override
        public CacheService.State deleteFromState(CacheService.State old, UUID id) {
            Map<UUID, PromptDTO> map = new HashMap<>(old.promptById());
            map.remove(id);
            return old.toBuilder()
                    .promptById(map)
                    .build();
        }
    }

    // ========== PromptGlobal Handler ==========
    public class PromptServiceHandler implements EntityUpdateHandler<PromptServiceMapDTO> {
        @Override
        public Mono<PromptServiceMapDTO> fetchById(String id) {
            return repository.findPromptGlobalById(id);
        }

        @Override
        public CacheService.State updateState(CacheService.State old, UUID id, PromptServiceMapDTO dto) {
            Map<UUID, PromptServiceMapDTO> map = new HashMap<>(old.promptSerivces());
            map.put(id, dto);
            return old.toBuilder()
                    .promptGlobals(map)
                    .build();
        }

        @Override
        public CacheService.State deleteFromState(CacheService.State old, UUID id) {
            Map<UUID, PromptServiceMapDTO> map = new HashMap<>(old.promptSerivces());
            map.remove(id);
            return old.toBuilder()
                    .promptGlobals(map)
                    .build();
        }
    }

    // ========== WebClient Handler ==========
    public class WebClientHandler implements EntityUpdateHandler<WebClientConfigDTO> {
        @Override
        public Mono<WebClientConfigDTO> fetchById(String id) {
            return repository.findWebClientConfigById(id);
        }

        @Override
        public CacheService.State updateState(CacheService.State old, UUID id, WebClientConfigDTO dto) {
            Map<UUID, WebClientConfigDTO> map = new HashMap<>(old.webClientConfigs());
            map.put(id, dto);
            return old.toBuilder()
                    .webClientConfigs(map)
                    .build();
        }

        @Override
        public CacheService.State deleteFromState(CacheService.State old, UUID id) {
            Map<UUID, WebClientConfigDTO> map = new HashMap<>(old.webClientConfigs());
            map.remove(id);
            return old.toBuilder()
                    .webClientConfigs(map)
                    .build();
        }
    }

    // ========== Handler 생성 팩토리 메서드 ==========

    public EntityUpdateHandler<?> getHandler(EntityType entityType) {
        return switch (entityType) {
            case AI_SERVICE -> new AiServiceHandler();
            case AI_MODEL -> new AiModelHandler();
            case API_KEY -> new ApiKeyHandler();
            case USER_ACCESS_KEY -> new UserAccessKeyHandler();
            case USER_ACCESS_KEY_SCOPE -> new UserAccessKeyScopeHandler();
            case PROMPT -> new PromptHandler();
            case PROMPT_SERVICE -> new PromptServiceHandler();
            case WEB_CLIENT -> new WebClientHandler();
        };
    }
}