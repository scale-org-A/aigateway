package com.aigateway.controlplane.service;

import com.aigateway.controlplane.client.LangchainClient;
import com.aigateway.controlplane.domain.dto.*;
import com.aigateway.controlplane.domain.enums.ModelPreference;
import com.aigateway.controlplane.domain.enums.ModelType;
import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ClientErrorCode;
import com.aigateway.controlplane.policy.RetryPolicy;
import com.aigateway.controlplane.tracing.TracingContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.SignalType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
@RequiredArgsConstructor
@Slf4j
public class AIGatewayService {

    private final RequestOrchestrationService orchestrationService;
    private final KeySelectionService keySelectionService;
    private final ConverterService converterService;
    private final AiServiceAdapter aiServiceAdapter;
    private final EmbeddingConverterService embeddingConverterService;
    private final EmbeddingAiServiceAdapter embeddingAiServiceAdapter;
    private final TokenService tokenService;
    private final PromptService promptService;
    private final RetryPolicy retryPolicy;
    private final HistoryService historyService;
    private final RouteSelectionService routeSelectionService;
    private final LangchainClient langchainClient;

    /**
     * 스트리밍 요청 처리 오케스트레이션
     *
     * @param inBoundDTO         클라이언트 요청
     * @param userApiKey         사용자 API 키
     * @param requestServiceName 클라이언트 요청 서비스네임
     * @param transactionId      트랜잭션 ID (Context에서도 접근 가능)
     * @return Flux<StreamChunkDTO> 스트리밍 청크
     */
    public Flux<StreamChunkDTO> processStreamRequest(InBoundDTO inBoundDTO, String userApiKey, String requestServiceName, String transactionId) {
        if (inBoundDTO == null || !StringUtils.hasText(inBoundDTO.getContent())) {
            return Flux.error(new BizException(ClientErrorCode.EMPTY_PROMPT));
        }

        String serviceName = requestServiceName.toLowerCase();

        if (RouteSelectionService.isVirtualRoute(serviceName)) {
            return resolveAndProcessRoute(inBoundDTO, userApiKey, transactionId);
        }
        
        boolean hasSession = StringUtils.hasText(inBoundDTO.getSessionId());

        if (!hasSession) {
            return streamWithPrompts(
                    inBoundDTO, userApiKey, serviceName, transactionId,
                    List.of(), List.of(), new StringBuilder()
            );
        }

        String sessionId = inBoundDTO.getSessionId().trim();
        String messageId = StringUtils.hasText(inBoundDTO.getMessageId()) ? inBoundDTO.getMessageId().trim() : "";
        String userContent = inBoundDTO.getContent().trim();
        String langchainTxId = LangchainClient.newLangchainTransactionId();

        return langchainClient.fetchContext(sessionId, langchainTxId)
                .flatMapMany(ctx -> {
                    List<LangchainClient.ConversationMessage> pairMessages = ctx.getMessages() != null
                            ? ctx.getMessages() : List.of();
                    List<LangchainClient.ConversationQuestion> orphanRows = ctx.getQuestions() != null
                            ? ctx.getQuestions() : List.of();

                    StringBuilder assistantBuffer = new StringBuilder();

                    return streamWithPrompts(
                            inBoundDTO, userApiKey, serviceName, transactionId,
                            pairMessages, orphanRows, assistantBuffer
                    ).doFinally(signal -> {
                        if (signal == SignalType.ON_COMPLETE || signal == SignalType.CANCEL) {
                            persistTurnQuietly(sessionId, langchainTxId, messageId, userContent,
                                    assistantBuffer, serviceName, transactionId, inBoundDTO.isRagQa());
                        }
                    });
                });
    }

    private void persistTurnQuietly(
            String sessionId,
            String langchainTxId,
            String messageId,
            String userContent,
            StringBuilder assistantBuffer,
            String serviceName,
            String transactionId,
            boolean ragQa
    ) {
        String assistantContent = assistantBuffer.toString().trim();
        if (assistantContent.isEmpty()) {
            return;
        }
        Map<String, Object> userMeta = new HashMap<>();
        userMeta.put("route", "/api/ai/" + serviceName + "/chat/stream");
        userMeta.put("transactionId", transactionId);
        userMeta.put("messageId", messageId);

        Map<String, Object> assistantMeta = new HashMap<>();
        if (ragQa && QaPromptBuilder.isNoContextAnswer(assistantContent)) {
            assistantMeta.put("noContext", true);
        }

        langchainClient.appendTurn(sessionId, langchainTxId, userContent, assistantContent, userMeta, assistantMeta)
                .subscribe(
                        v -> {},
                        e -> log.error("[{}] langchain appendTurn failed sessionId={}", transactionId, sessionId, e)
                );
    }

    private Flux<StreamChunkDTO> streamWithPrompts(
            InBoundDTO inBoundDTO,
            String userApiKey,
            String serviceName,
            String transactionId,
            List<LangchainClient.ConversationMessage> pairMessages,
            List<LangchainClient.ConversationQuestion> orphanRows,
            StringBuilder assistantBuffer
    ) {
        StringBuilder responseBuilder = new StringBuilder();
        ModelType modelType = ModelType.MULTIMODAL;
        String modelCode = inBoundDTO.getModelCode();
        ModelPreference modelPreference = ModelPreference.from(inBoundDTO.getModelPreference());
        String userContent = inBoundDTO.getContent().trim();
        boolean hasOrphans = QaContentBuilder.hasOrphanQuestions(orphanRows);
        boolean hasPairHistory = QaContentBuilder.hasPairHistory(pairMessages);
        boolean hasConversationHistory = QaContentBuilder.hasConversationHistory(pairMessages, orphanRows);

        return TracingContext.deferFluxWithMdc(ctx ->
                orchestrationService.buildContext(
                                serviceName, userApiKey, modelType, transactionId,
                                modelCode != null && !modelCode.isBlank(),
                                modelPreference,
                                inBoundDTO.isRagIndexing())
                        .flatMapMany(oc -> {
                            ModelDetail modelDetail = (modelCode != null && !modelCode.isBlank())
                                    ? orchestrationService.selectModelByUser(oc.aiSnapshot(), modelCode, modelType.toString().toLowerCase())
                                    : oc.modelDetail();

                            AiCallMetadataDTO metadata = oc.metadata();
                            metadata.setModelCode(modelDetail.getCode());
                            metadata.setModelId(modelDetail.getModelId());

                            String routedModelCode = modelDetail.getCode();
                            long routedModelMaxResToken = modelDetail.getMaxResToken();

                            final boolean isRagQa = inBoundDTO.isRagQa();
                            final List<QaCitationDTO> ragCitations = isRagQa && inBoundDTO.getCitations() != null
                                    ? new ArrayList<>(inBoundDTO.getCitations())
                                    : List.of();

                            final String fullSystemPrompt;
                            final String fullUserPrompt;
                            final String loggableSystemPrompt;
                            final String loggableUserPrompt;
                            if (isRagQa) {
                                String systemPrompt = QaPromptBuilder.buildSystemPrompt(
                                        ragCitations, hasOrphans, hasPairHistory);
                                String userPrompt = QaContentBuilder.buildUserPrompt(
                                        userContent, pairMessages, orphanRows);
                                fullSystemPrompt = systemPrompt;
                                fullUserPrompt = userPrompt;
                                loggableSystemPrompt = systemPrompt;
                                loggableUserPrompt = userPrompt;
                            } else {
                                PromptResult promptResult = promptService.applyPrompts(
                                        inBoundDTO, serviceName, oc.userContext(), oc.aiSnapshot());

                                String systemPrompt = promptResult.getFullSystemPrompt();
                                if (hasConversationHistory) {
                                    systemPrompt = QaContentBuilder.appendHistoryGuidanceToSystem(systemPrompt);
                                }

                                String loggableSystem = promptResult.getLoggableSystemPrompt();
                                if (hasConversationHistory) {
                                    loggableSystem = QaContentBuilder.appendHistoryGuidanceToSystem(loggableSystem);
                                }

                                String userPrompt = QaContentBuilder.buildUserPrompt(
                                        promptResult.getFullUserPrompt(), pairMessages, orphanRows);
                                String loggableUser = QaContentBuilder.buildUserPrompt(
                                        promptResult.getLoggableUserPrompt(), pairMessages, orphanRows);

                                fullSystemPrompt = systemPrompt;
                                fullUserPrompt = userPrompt;
                                loggableSystemPrompt = loggableSystem;
                                loggableUserPrompt = loggableUser;
                            }

                            int priceLevel = modelDetail.getPriceLevel() != null ? modelDetail.getPriceLevel() : 0;

                            return converterService.convertToAiServiceRequest(
                                            fullUserPrompt,
                                            routedModelCode,
                                            serviceName,
                                            routedModelMaxResToken,
                                            fullSystemPrompt,
                                            inBoundDTO.getParts(),
                                            priceLevel
                                    )
                                    .flatMapMany(wrapper -> {
                                        AtomicBoolean streamStarted = new AtomicBoolean(false);

                                        return aiServiceAdapter.callAiServiceApi(
                                                        wrapper.getServiceName(),
                                                        wrapper.getModel(),
                                                        wrapper.getRequestDTO(),
                                                        oc.decryptedKey()
                                                )
                                                .doOnNext(x -> streamStarted.compareAndSet(false, true))
                                                .retryWhen(retryPolicy.streamRetry(streamStarted))
                                                .index()
                                                .map(t -> toStreamChunk(t, metadata, oc.userContext()))
                                                .flatMap(chunk -> {
                                                    if (chunk.getContent() != null) {
                                                        responseBuilder.append(chunk.getContent());
                                                        if (assistantBuffer != null) {
                                                            assistantBuffer.append(chunk.getContent());
                                                        }
                                                    }
                                                    if (isRagQa && Boolean.TRUE.equals(chunk.getIsLast())) {
                                                        chunk.setSessionId(inBoundDTO.getSessionId().trim());
                                                        chunk.setMessageId(inBoundDTO.getMessageId().trim());
                                                        List<QaCitationDTO> effective = QaPromptBuilder.isNoContextAnswer(responseBuilder.toString().trim())
                                                                ? List.of()
                                                                : ragCitations;
                                                        chunk.setCitations(effective);
                                                    }
                                                    return processLastChunk(chunk, oc.userContext(), metadata);
                                                })
                                                .doOnError(e -> TracingContext.runWithMdc(ctx, () -> {
                                                    historyService.updateFailure(metadata, e);
                                                    keySelectionService.recordFailureSync(oc.keyId(), e);
                                                }))
                                                .doOnComplete(() -> keySelectionService.recordSuccessSync(oc.keyId()))
                                                .doFinally(signal -> TracingContext.runWithMdc(ctx, () -> {
                                                    if (signal == SignalType.CANCEL) {
                                                        historyService.updateCancel(metadata);
                                                    }
                                                    String response = responseBuilder.toString();
                                                    historyService.logChatHistory(metadata, loggableSystemPrompt, loggableUserPrompt, response);
                                                    handleStreamTermination(signal, oc.keyId());
                                                }));
                                    });
                        })
        );
    }

    /**
     * 스트리밍 응답 청크 변환
     * - 외부 AI 서비스 JSON → 내부 표준 StreamChunkDTO로 변환
     * - 첫 번째 청크(index == 0)에만 userNo 세팅, Observation/Tracing 태그로 활용한다.
     *
     * @param t           (index, rawChunkJson) 튜플
     * @param metadata    요청된 AI 서비스 메타데이터
     * @param userContext 사용자 컨텍스트
     * @return 변환된 StreamChunkDTO
     */
    private StreamChunkDTO toStreamChunk(
            reactor.util.function.Tuple2<Long, String> t,
            AiCallMetadataDTO metadata,
            UserContext userContext
    ) {
        long index = t.getT1();
        String chunkJson = t.getT2();
        StreamChunkDTO chunk = converterService.routeStreamChunk(chunkJson, metadata.getServiceName(), metadata.getModelCode());

        if (index == 0) {
            chunk.setUserNo(userContext.getUserConfig().getUserNo());
        }
        return chunk;
    }

    /**
     * 마지막 스트리밍 청크 처리
     * <p>
     * - 메타데이터 업데이트 (statusCode, tokens, latency)
     * - 토큰 사용량 집계 및 발행
     *
     * @param chunk       변환된 스트리밍 청크
     * @param userContext 사용자 컨텍스트
     * @param metadata    메타데이터 (업데이트됨)
     * @return 처리 후 동일한 StreamChunkDTO
     */
    private Mono<StreamChunkDTO> processLastChunk(
            StreamChunkDTO chunk,
            UserContext userContext,
            AiCallMetadataDTO metadata
    ) {
        // isLast == true이고 outputTokens 있을 때만 진짜 완료 처리
        if (Boolean.TRUE.equals(chunk.getIsLast()) && chunk.getOutputTokens() != null) {
            historyService.updateSuccess(metadata, chunk);
            return tokenService.updateTokenUsage(userContext, chunk, metadata).thenReturn(chunk);
        }

        return Mono.just(chunk);
    }


    /**
     * "route" 서비스명 수신 시 최적 모델을 선택하여 실제 서비스로 위임
     * 1) 유저 허용 서비스 목록 로딩 (in-memory)
     * 2) RouteSelectionService → 성능 통계 기반 최적 (serviceName, modelCode) 선택
     * 3) 선택된 serviceName + modelCode로 processStreamRequest 재호출
     */
    private Flux<StreamChunkDTO> resolveAndProcessRoute(InBoundDTO inBoundDTO, String userApiKey, String transactionId) {
        ModelPreference modelPreference = ModelPreference.from(inBoundDTO.getModelPreference());
        return routeSelectionService.resolveRouteForUser(userApiKey, modelPreference)
                .flatMapMany(stat -> {
                    logRouteResolved(transactionId, stat, modelPreference);
                    InBoundDTO routedRequest = InBoundDTO.builder()
                            .modelCode(stat.getModelCode())
                            .modelPreference(inBoundDTO.getModelPreference())
                            .content(inBoundDTO.getContent())
                            .parts(inBoundDTO.getParts())
                            .sessionId(inBoundDTO.getSessionId())
                            .messageId(inBoundDTO.getMessageId())
                            .ragQa(inBoundDTO.isRagQa())
                            .citations(inBoundDTO.getCitations())
                            .ragIndexing(inBoundDTO.isRagIndexing())
                            .build();
                    return processStreamRequest(routedRequest, userApiKey, stat.getServiceName(), transactionId);
                });
    }

    private void logRouteResolved(String transactionId, ModelPerformanceStat stat, ModelPreference preference) {
        log.info("[ROUTE][{}] resolved service={} model={} preference={}",
                transactionId, stat.getServiceName(), stat.getModelCode(),
                preference == null ? "DEFAULT" : preference);
    }

    /**
     * 스트리밍 종료 시점 공통 처리
     * <p>
     * - 스트리밍 종료 원인을 SignalType으로 구분한다.
     * ON_COMPLETE : 정상 종료 (별도 처리 없음)
     * ON_ERROR    : 에러 종료 (에러는 doOnError에서 처리)
     * CANCEL      : 클라이언트 요청 취소
     *
     * @param signal        스트림 종료 시그널 타입
     * @param selectedKeyId 사용된 AI API Key ID
     */
    private void handleStreamTermination(SignalType signal, UUID selectedKeyId) {
        if (signal == SignalType.CANCEL) {
            log.info("Stream cancelled by client. keyId={}", selectedKeyId);
            // 여기서 정책 결정
        }
    }

    /**
     * 임베딩 요청 처리 오케스트레이션
     *
     * @param inbound       RAG 요청 DTO (inputs: List<{itemId, content}>)
     * @param userApiKey    사용자 API 키 (UAK)
     * @param aiServiceName AI 서비스명 (openai / gemini)
     * @param transactionId 트랜잭션 ID
     * @return EmbeddingOutboundDTO (results: List<{itemId, embedding}>)
     */
    public Mono<EmbeddingOutboundDTO> processEmbeddingRequest(EmbeddingInBoundDTO inbound, String userApiKey, String aiServiceName, String transactionId) {
        String serviceName = aiServiceName.toLowerCase();
        ModelType modelType = ModelType.EMBEDDING;

        return orchestrationService.buildContext(serviceName, userApiKey, modelType, transactionId,false)
                .flatMap(oc -> {
                    String modelCode = oc.modelDetail().getCode();
                    AiCallMetadataDTO metadata = oc.metadata();

                    // 1) 요청 변환 → 2) 외부 AI 호출 + retry → 3) 응답 변환
                    return embeddingConverterService.convertToEmbeddingRequest(serviceName, inbound, modelCode)
                            .flatMap(requestDTO ->
                                    embeddingAiServiceAdapter.callEmbeddingApi(serviceName, modelCode, requestDTO, oc.decryptedKey())
                                            .retryWhen(retryPolicy.embeddingRetry())
                            )
                            .map(rawJson -> embeddingConverterService.convertEmbeddingResponse(serviceName, inbound, rawJson, modelCode))
                            // 4) 성공 처리 → 토큰 발행 → OutboundDTO 반환
                            .flatMap(dto -> {
                                historyService.updateSuccess(metadata, dto);

                                EmbeddingOutboundDTO outbound = EmbeddingOutboundDTO.builder()
                                        .results(dto.getResults().stream()
                                                .map(r -> EmbeddingOutboundDTO.EmbeddingResult.builder()
                                                        .itemId(r.getItemId())
                                                        .embedding(r.getEmbedding())
                                                        .build())
                                                .toList())
                                        .model(dto.getModel())
                                        .inputTokens(dto.getInputTokens())
                                        .build();

                                return tokenService.updateEmbeddingTokenUsage(oc.userContext(), dto, metadata)
                                        .thenReturn(outbound);
                            })
                            // 에러 시 실패 기록 + 키 블랙리스트
                            .doOnError(e -> {
                                historyService.updateFailure(metadata, e);
                                keySelectionService.recordFailureSync(oc.keyId(), e);
                            })
                            // 성공 시 키 블랙리스트 해제
                            .doOnSuccess(outbound -> keySelectionService.recordSuccessSync(oc.keyId()))
                            // 종료 시 ES 히스토리 적재 (content 요청, 응답은 벡터라 생략)
                            .doFinally(signal -> historyService.logEmbeddingHistory(metadata, inbound.getInputs().size()));
                });
    }
}
