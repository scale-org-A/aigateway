package com.aigateway.controlplane.cache;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.aigateway.controlplane.domain.dto.ModelPerformanceStat;
import com.aigateway.controlplane.domain.entity.AiApiKeyDTO;
import com.aigateway.controlplane.domain.entity.AiModelDTO;
import com.aigateway.controlplane.domain.entity.AiServiceDTO;
import com.aigateway.controlplane.domain.entity.PromptDTO;
import com.aigateway.controlplane.domain.entity.PromptServiceMapDTO;
import com.aigateway.controlplane.domain.entity.UserAccessKeyDTO;
import com.aigateway.controlplane.domain.entity.UserAccessKeyScopeDTO;
import com.aigateway.controlplane.domain.entity.WebClientConfigDTO;
import com.aigateway.controlplane.event.ConfigRefreshedEvent;
import com.aigateway.controlplane.redis.repository.RedisRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {

    private final RedisRepository repository;
    private final ApplicationEventPublisher publisher;
    private final EntityHandlers entityHandlers;
    private final AtomicReference<State> stateRef = new AtomicReference<>(State.empty());

    /**
     * SnapshotService가 읽는 현재 캐시
     */
    public State current() {
        return stateRef.get();
    }

    /**
     * 캐시 구조체(원본 DTO 조각들)
     */
    public record State(
            Map<String, AiServiceDTO> aiServiceByName,
            Map<UUID, AiServiceDTO> aiServiceById,
            Map<UUID, AiModelDTO> aiModelById,
            Map<UUID, PromptDTO> promptById,

            // uak는 "UUID 문자열"로 헤더에서 들어온다고 했으니 key도 UUID 문자열로 유지
            Map<String, UserAccessKeyDTO> userAccessKeyByUakKey,
            Map<UUID, UserAccessKeyDTO> userAccessKeyById,

            Map<UUID, AiApiKeyDTO> aiApiKeyById,
            Map<UUID, UserAccessKeyScopeDTO> uakScopeById,

            Map<UUID, PromptServiceMapDTO> promptSerivces,
            Map<UUID, WebClientConfigDTO> webClientConfigs,

            // admin이 1시간마다 ES 집계 기반으로 적재하는 모델 성능 통계 (key=modelCode)
            Map<String, ModelPerformanceStat> modelStatByCode,

            Instant loadedAt
    ) {
        public static State empty() {
            return new State(
                    Map.of(), Map.of(), Map.of(), Map.of(),
                    Map.of(), Map.of(),
                    Map.of(), Map.of(),
                    Map.of(), Map.of(),
                    Map.of(),
                    Instant.EPOCH
            );
        }

        /**
         * Builder 패턴으로 State 생성 (부분 업데이트용)
         */
        public StateBuilder toBuilder() {
            return new StateBuilder(this);
        }

        public static class StateBuilder {
            private Map<String, AiServiceDTO> aiServiceByName;
            private Map<UUID, AiServiceDTO> aiServiceById;
            private Map<UUID, AiModelDTO> aiModelById;
            private Map<UUID, PromptDTO> promptById;
            private Map<String, UserAccessKeyDTO> userAccessKeyByUakKey;
            private Map<UUID, UserAccessKeyDTO> userAccessKeyById;
            private Map<UUID, AiApiKeyDTO> aiApiKeyById;
            private Map<UUID, UserAccessKeyScopeDTO> uakScopeById;
            private Map<UUID, PromptServiceMapDTO> promptServices;
            private Map<UUID, WebClientConfigDTO> webClientConfigs;
            private Map<String, ModelPerformanceStat> modelStatByCode;

            StateBuilder(State state) {
                this.aiServiceByName = state.aiServiceByName();
                this.aiServiceById = state.aiServiceById();
                this.aiModelById = state.aiModelById();
                this.promptById = state.promptById();
                this.userAccessKeyByUakKey = state.userAccessKeyByUakKey();
                this.userAccessKeyById = state.userAccessKeyById();
                this.aiApiKeyById = state.aiApiKeyById();
                this.uakScopeById = state.uakScopeById();
                this.promptServices = state.promptSerivces();
                this.webClientConfigs = state.webClientConfigs();
                this.modelStatByCode = state.modelStatByCode();
            }

            public StateBuilder aiServiceByName(Map<String, AiServiceDTO> map) {
                this.aiServiceByName = Collections.unmodifiableMap(map);
                return this;
            }

            public StateBuilder aiServiceById(Map<UUID, AiServiceDTO> map) {
                this.aiServiceById = Collections.unmodifiableMap(map);
                return this;
            }

            public StateBuilder aiModelById(Map<UUID, AiModelDTO> map) {
                this.aiModelById = Collections.unmodifiableMap(map);
                return this;
            }

            public StateBuilder promptById(Map<UUID, PromptDTO> map) {
                this.promptById = Collections.unmodifiableMap(map);
                return this;
            }

            public StateBuilder userAccessKeyByUakKey(Map<String, UserAccessKeyDTO> map) {
                this.userAccessKeyByUakKey = Collections.unmodifiableMap(map);
                return this;
            }

            public StateBuilder userAccessKeyById(Map<UUID, UserAccessKeyDTO> map) {
                this.userAccessKeyById = Collections.unmodifiableMap(map);
                return this;
            }

            public StateBuilder aiApiKeyById(Map<UUID, AiApiKeyDTO> map) {
                this.aiApiKeyById = Collections.unmodifiableMap(map);
                return this;
            }

            public StateBuilder uakScopeById(Map<UUID, UserAccessKeyScopeDTO> map) {
                this.uakScopeById = Collections.unmodifiableMap(map);
                return this;
            }

            public StateBuilder promptGlobals(Map<UUID, PromptServiceMapDTO> map) {
                this.promptServices = Collections.unmodifiableMap(map);
                return this;
            }

            public StateBuilder webClientConfigs(Map<UUID, WebClientConfigDTO> map) {
                this.webClientConfigs = Collections.unmodifiableMap(map);
                return this;
            }

            public StateBuilder modelStatByCode(Map<String, ModelPerformanceStat> map) {
                this.modelStatByCode = Collections.unmodifiableMap(map);
                return this;
            }

            public State build() {
                return new State(
                        aiServiceByName,
                        aiServiceById,
                        aiModelById,
                        promptById,
                        userAccessKeyByUakKey,
                        userAccessKeyById,
                        aiApiKeyById,
                        uakScopeById,
                        promptServices,
                        webClientConfigs,
                        modelStatByCode,
                        Instant.now()
                );
            }
        }
    }

    /**
     * 모든 빈 초기화 완료 후 실행 (InitDataLoader 이후)
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("ApplicationReadyEvent 수신 - CacheService warmUp 시작");
        warmUp("application-ready")
                .doOnSuccess(v -> {
                    log.info("CacheService warmUp 완료");
                    publisher.publishEvent(
                            new ConfigRefreshedEvent(this, "warmup")
                    );
                })
                .doOnError(e -> log.error("CacheService warmUp 실패: {}", e.getMessage()))
                .subscribe();
    }

    /**
     * 부팅/전체 재로딩
     *
     * @param source 호출 출처 ("application-ready", "pubsub-all", etc.)
     */
    public Mono<Void> warmUp(String source) {
        log.info("🔄 [전체 캐시 로딩] 시작: source={}", source);

        Mono<reactor.util.function.Tuple5<
                List<AiServiceDTO>,
                List<AiModelDTO>,
                List<AiApiKeyDTO>,
                List<UserAccessKeyDTO>,
                List<UserAccessKeyScopeDTO>
                >> part1 =
                Mono.zip(
                        repository.findAllAiServices(),
                        repository.findAllAiModels(),
                        repository.findAllAiApiKeys(),
                        repository.findAllUserAccessKeys(),
                        repository.findAllUserAccessKeyScopes()
                );

        Mono<reactor.util.function.Tuple4<
                List<PromptDTO>,
                List<PromptServiceMapDTO>,
                List<WebClientConfigDTO>,
                List<ModelPerformanceStat>>> part2 =
                Mono.zip(
                        repository.findAllPrompts(),
                        repository.findAllPromptService(),
                        repository.findAllWebClientConfig(),
                        repository.findAllModelPerformanceStats()
                );

        return Mono.zip(part1, part2)
                .map(t -> {
                    var a = t.getT1(); // Tuple5
                    var b = t.getT2(); // Tuple4
                    return buildState(
                            a.getT1(), a.getT2(), a.getT3(), a.getT4(), a.getT5(),
                            b.getT1(), b.getT2(), b.getT3(), b.getT4()
                    );
                })
                .doOnNext(stateRef::set)
                .doOnNext(state -> {
                    logCounts(state);
                    log.info("✅ [전체 캐시 로딩] 완료: source={}", source);
                })
                .onErrorResume(e -> {
                    log.error("❌ [전체 캐시 로딩] 실패: source={}, error={}", source, e.getMessage());
                    stateRef.set(State.empty());
                    return Mono.empty();
                })
                .then();
    }

    /**
     * admin 배치 갱신 — 모델 성능 통계만 Redis에서 재로딩
     * pub/sub 메시지: config:REFRESH:modelstat
     */
    public Mono<Void> refreshModelStats() {
        return repository.findAllModelPerformanceStats()
                .doOnNext(stats -> {
                    Map<String, ModelPerformanceStat> map = stats.stream()
                            .collect(Collectors.toMap(
                                    ModelPerformanceStat::getModelCode,
                                    s -> s,
                                    (a, b) -> b
                            ));
                    stateRef.updateAndGet(old -> old.toBuilder()
                            .modelStatByCode(map)
                            .build());
                    log.info("모델 성능 통계 갱신 완료: {}건", stats.size());
                })
                .then();
    }

    /**
     * Pub/Sub 메시지 처리 (단건 CREATE/UPDATE/DELETE)
     *
     * @param method CRUD 메서드 (CREATE, UPDATE, DELETE)
     * @param entity 엔티티명
     * @param id     엔티티 ID
     */
    public Mono<Void> handlePubSubMessage(String method, String entity, String id) {
        log.debug("Pub/Sub 메시지 처리: method={}, entity={}, id={}", method, entity, id);

        // 1. EntityType 검증
        if (!EntityType.isValid(entity)) {
            log.warn("알 수 없는 entity: {}", entity);
            return Mono.empty();
        }

        // 2. UUID 검증
        UUID uuid;
        try {
            uuid = UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            log.error("잘못된 UUID 형식: id={}", id);
            return Mono.empty();
        }

        // 3. enum 변환
        EntityType entityType = EntityType.from(entity);

        return switch (method.toUpperCase()) {
            case "CREATE", "UPDATE" -> addOrUpdateEntity(entityType, uuid);
            case "DELETE" -> deleteEntity(entityType, uuid);
            default -> {
                log.warn("알 수 없는 method={}, 캐시 갱신 건너뜀", method);
                yield Mono.empty();
            }
        };
    }

    // ----------------------------
    // full build (warmUp용)
    // ----------------------------
    private State buildState(
            List<AiServiceDTO> aiServices,
            List<AiModelDTO> aiModels,
            List<AiApiKeyDTO> aiApiKeys,
            List<UserAccessKeyDTO> userAccessKeys,
            List<UserAccessKeyScopeDTO> scopes,
            List<PromptDTO> prompts,
            List<PromptServiceMapDTO> promptServices,
            List<WebClientConfigDTO> webClients,
            List<ModelPerformanceStat> modelStats
    ) {
        Map<String, AiServiceDTO> byName = new HashMap<>();
        Map<UUID, AiServiceDTO> byId = new HashMap<>();
        for (AiServiceDTO s : aiServices) {
            byName.put(s.getServiceName().toLowerCase(), s);
            byId.put(s.getServiceId(), s);
        }

        Map<UUID, AiModelDTO> modelById = aiModels.stream()
                .collect(Collectors.toMap(AiModelDTO::getModelId, m -> m, (a, b) -> a));

        Map<UUID, PromptDTO> promptById = prompts.stream()
                .collect(Collectors.toMap(PromptDTO::getPromptId, p -> p, (a, b) -> a));

        Map<UUID, UserAccessKeyDTO> uakById = new HashMap<>();
        Map<String, UserAccessKeyDTO> uakByKey = new HashMap<>();
        for (UserAccessKeyDTO u : userAccessKeys) {
            uakById.put(u.getUakId(), u);
            uakByKey.put(u.getUakId().toString(), u); // ✅ 헤더(UUID 문자열)로 조회
        }

        Map<UUID, AiApiKeyDTO> apiKeyById = aiApiKeys.stream()
                .collect(Collectors.toMap(AiApiKeyDTO::getAiKeyId, k -> k, (a, b) -> a));

        Map<UUID, UserAccessKeyScopeDTO> scopeById = scopes.stream()
                .collect(Collectors.toMap(UserAccessKeyScopeDTO::getAccessId, s -> s, (a, b) -> a));

        Map<UUID, PromptServiceMapDTO> pgById = promptServices.stream()
                .collect(Collectors.toMap(PromptServiceMapDTO::getId, x -> x, (a, b) -> a));

        Map<UUID, WebClientConfigDTO> wcById = webClients.stream()
                .collect(Collectors.toMap(WebClientConfigDTO::getWebClientConfigId, x -> x, (a, b) -> a));

        Map<String, ModelPerformanceStat> statByCode = modelStats.stream()
                .collect(Collectors.toMap(ModelPerformanceStat::getModelCode, s -> s, (a, b) -> b));

        return new State(
                Collections.unmodifiableMap(byName),
                Collections.unmodifiableMap(byId),
                Collections.unmodifiableMap(modelById),
                Collections.unmodifiableMap(promptById),
                Collections.unmodifiableMap(uakByKey),
                Collections.unmodifiableMap(uakById),
                Collections.unmodifiableMap(apiKeyById),
                Collections.unmodifiableMap(scopeById),
                Collections.unmodifiableMap(pgById),
                Collections.unmodifiableMap(wcById),
                Collections.unmodifiableMap(statByCode),
                Instant.now()
        );
    }

    // ----------------------------
    // 단건 CREATE/UPDATE 처리
    // ----------------------------
    private Mono<Void> addOrUpdateEntity(EntityType entityType, UUID id) {

        EntityUpdateHandler<?> handler = entityHandlers.getHandler(entityType);

        return handler.fetchById(id.toString())
                .doOnNext(dto -> {
                    stateRef.updateAndGet(old -> {
                        EntityUpdateHandler<Object> typedHandler = (EntityUpdateHandler<Object>) handler;
                        return typedHandler.updateState(old, id, dto);
                    });
                    log.debug("Entity 업데이트 완료: entity={}, id={}", entityType, id);
                })
                .switchIfEmpty(Mono.fromRunnable(() ->
                        log.warn("Redis에서 id를 찾을 수 없음: entity={}, id={}", entityType, id)
                ))
                .then();
    }

    // ----------------------------
    // 단건 DELETE 처리
    // ----------------------------
    private Mono<Void> deleteEntity(EntityType entityType, UUID uuid) {
        return Mono.fromRunnable(() -> {
            stateRef.updateAndGet(old -> {
                EntityUpdateHandler<?> handler = entityHandlers.getHandler(entityType);
                return handler.deleteFromState(old, uuid);
            });
            log.debug("Entity 삭제 처리 완료: entity={}, id={}", entityType, uuid);
        }).then();
    }

    private void logCounts(State s) {
        log.info("=== Cache LoadedAt={} ===", s.loadedAt());
        log.info("AI 서비스: {}", s.aiServiceByName().size());
        log.info("AI 모델: {}", s.aiModelById().size());
        log.info("AI API 키: {}", s.aiApiKeyById().size());
        log.info("UAK: {}", s.userAccessKeyByUakKey().size());
        log.info("UAK Scope: {}", s.uakScopeById().size());
        log.info("Prompt: {}", s.promptById().size());
        log.info("promptSerivces: {}", s.promptSerivces().size());
        log.info("WebClientConfig: {}", s.webClientConfigs().size());
        log.info("ModelPerformanceStat: {}", s.modelStatByCode().size());
    }
}
