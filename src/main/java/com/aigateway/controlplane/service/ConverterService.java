package com.aigateway.controlplane.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.aigateway.controlplane.config.AiServiceProperties;
import com.aigateway.controlplane.domain.claude.request.ClaudeTextRequest;
import com.aigateway.controlplane.domain.dto.AiServiceRequestWrapper;
import com.aigateway.controlplane.domain.dto.InBoundDTO;
import com.aigateway.controlplane.util.FileTypeDetector;
import com.aigateway.controlplane.util.SupportedMimeTypes;
import com.aigateway.controlplane.domain.dto.StreamChunkDTO;
import com.aigateway.controlplane.domain.gemini.request.Content;
import com.aigateway.controlplane.domain.gemini.request.GenerateContentRequest;
import com.aigateway.controlplane.domain.gemini.request.Part;
import com.aigateway.controlplane.domain.openai.responses.request.OpenAIResponsesRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ClientErrorCode;
import com.aigateway.controlplane.exception.ServerErrorCode;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConverterService {
    private static final ObjectMapper mapper = new ObjectMapper();

    private final AiServiceProperties aiServiceProperties;

    public Mono<AiServiceRequestWrapper> convertToAiServiceRequest(
            String promptedContent,
            String routedModel,
            String serviceName,
            long maxResToken,
            String systemPrompt,
            List<InBoundDTO.Part> parts,
            int priceLevel
    ) {
        Object requestDTO = routeRequest(serviceName, routedModel, promptedContent, maxResToken, systemPrompt, parts, priceLevel);

        // WrapperDTO로 감싸서 반환
        return Mono.just(AiServiceRequestWrapper.builder()
                .serviceName(serviceName)
                .model(routedModel)
                .requestDTO(requestDTO)
                .build());
    }

    // ========================================
    // Request 변환 (InBoundDTO → AI Service Request)
    // ========================================

    /**
     * AI Service별 요청 DTO 변환 라우팅
     *
     * @param serviceName AI 서비스명 ("openai", "gemini", "claude")
     * @param routedModel 선택된 모델명
     * @param prompt      프롬프트 (텍스트 + 프롬프트 정책 적용 완료)
     * @param parts       멀티모달 파트 목록 (null 또는 빈 경우 텍스트 전용)
     * @return AI Service별 요청 DTO
     */
    private Object routeRequest(String serviceName, String routedModel, String prompt, long maxResToken, String systemPrompt, List<InBoundDTO.Part> parts, int priceLevel) {
        switch (serviceName.toLowerCase()) {
            case "openai":
                return convertToOpenAIResponsesRequest(routedModel, prompt, maxResToken, systemPrompt, parts);
            case "gemini":
                return convertToGeminiRequest(prompt, maxResToken, systemPrompt, parts);
            case "claude":
                return convertToClaudeRequest(routedModel, prompt, maxResToken, systemPrompt, parts, priceLevel);
            default:
                log.warn("Unsupported AI service requested: {}", serviceName);
                throw new BizException(ClientErrorCode.UNSUPPORTED_AI_SERVICE);
        }
    }

    private List<InBoundDTO.Part> getMediaParts(List<InBoundDTO.Part> parts, Set<String> supported) {
        if (parts == null || parts.isEmpty()) return List.of();
        return parts.stream()
                .filter(p -> p.getBase64() != null)
                .peek(p -> {
                    String mime = FileTypeDetector.detect(p.getBase64(), p.getMimeType());
                    if (!supported.contains(mime)) {
                        log.warn("Unsupported file type: detected={}", mime);
                        throw new BizException(ClientErrorCode.UNSUPPORTED_FILE_TYPE);
                    }
                })
                .collect(Collectors.toList());
    }

    /**
     * OpenAI Responses API 요청으로 변환
     * - 시스템 프롬프트: instructions 필드 (messages 배열 제거)
     * - 멀티모달: input_image / input_file ContentPart
     */
    private OpenAIResponsesRequest convertToOpenAIResponsesRequest(String routedModel, String userPrompt, long maxResToken, String systemPrompt, List<InBoundDTO.Part> parts) {
        List<InBoundDTO.Part> mediaParts = getMediaParts(parts, SupportedMimeTypes.OPENAI);

        List<OpenAIResponsesRequest.ContentPart> contentParts = new ArrayList<>();
        if (userPrompt != null && !userPrompt.isBlank()) {
            contentParts.add(OpenAIResponsesRequest.ContentPart.builder()
                    .type(OpenAIResponsesRequest.PART_TEXT)
                    .text(userPrompt)
                    .build());
        }
        for (InBoundDTO.Part part : mediaParts) {
            String mimeType = FileTypeDetector.detect(part.getBase64(), part.getMimeType());
            String dataUrl = "data:" + mimeType + ";base64," + part.getBase64();
            if (mimeType.startsWith("image/")) {
                contentParts.add(OpenAIResponsesRequest.ContentPart.builder()
                        .type(OpenAIResponsesRequest.PART_IMAGE)
                        .imageUrl(dataUrl)
                        .build());
            } else {
                contentParts.add(OpenAIResponsesRequest.ContentPart.builder()
                        .type(OpenAIResponsesRequest.PART_FILE)
                        .fileData(dataUrl)
                        .filename("document")
                        .build());
            }
        }

        List<OpenAIResponsesRequest.Tool> tools = null;
        if (aiServiceProperties.getOpenai().isWebSearchEnabled()) {
            tools = List.of(OpenAIResponsesRequest.Tool.builder()
                    .type(OpenAIResponsesRequest.TOOL_WEB_SEARCH)
                    .build());
        }

        return OpenAIResponsesRequest.builder()
                .model(routedModel)
                .input(List.of(OpenAIResponsesRequest.InputItem.builder()
                        .role(OpenAIResponsesRequest.ROLE_USER)
                        .content(contentParts)
                        .build()))
                .instructions(systemPrompt != null && !systemPrompt.isBlank() ? systemPrompt : null)
                .maxOutputTokens((int) maxResToken)
                .temperature(1.0)
                .stream(true)
                .tools(tools)
                .build();
    }

    /**
     * Gemini GenerateContentRequest로 변환
     * parts가 있으면 inlineData로 첨부 (이미지, PDF 등 모두 지원)
     */
    private GenerateContentRequest convertToGeminiRequest(String prompt, long maxResToken, String systemPrompt, List<InBoundDTO.Part> parts) {
        List<InBoundDTO.Part> mediaParts = getMediaParts(parts, SupportedMimeTypes.GEMINI);

        List<Part> gParts = new ArrayList<>();
        if (prompt != null && !prompt.isBlank()) {
            gParts.add(Part.builder().text(prompt).build());
        }
        for (InBoundDTO.Part part : mediaParts) {
            String mimeType = FileTypeDetector.detect(part.getBase64(), part.getMimeType());
            gParts.add(Part.builder()
                    .inlineData(Part.Blob.builder()
                            .mimeType(mimeType)
                            .data(part.getBase64())
                            .build())
                    .build());
        }

        Content content = Content.builder()
                .parts(gParts)
                .role("user")
                .build();

        Content systemInstruction = (systemPrompt != null && !systemPrompt.isBlank())
                ? Content.builder()
                .parts(List.of(Part.builder().text(systemPrompt).build()))
                .build()
                : null;

        List<GenerateContentRequest.Tool> tools = null;
        if (aiServiceProperties.getGemini().isWebSearchEnabled()) {
            tools = List.of(GenerateContentRequest.Tool.builder()
                    .googleSearch(new GenerateContentRequest.Tool.GoogleSearch())
                    .build());
        }

        return GenerateContentRequest.builder()
                .contents(List.of(content))
                .systemInstruction(systemInstruction)
                .generationConfig(
                        GenerateContentRequest.GenerationConfig.builder()
                                .temperature(1.0)
                                .candidateCount(1)
                                .maxOutputTokens((int) maxResToken)
                                .topP(null)
                                .topK(null)
                                .build()
                )
                .tools(tools)
                .build();
    }

    /**
     * Claude CreateMessageRequest로 변환
     * parts가 있으면 멀티모달 content 구성
     * - 이미지(image/*): type="image"
     * - PDF 등 문서: type="document"
     */
    private ClaudeTextRequest convertToClaudeRequest(String routedModel, String prompt, long maxResToken, String systemPrompt, List<InBoundDTO.Part> parts, int priceLevel) {
        List<InBoundDTO.Part> mediaParts = getMediaParts(parts, SupportedMimeTypes.CLAUDE);

        List<ClaudeTextRequest.Content> contentList = new ArrayList<>();
        for (InBoundDTO.Part part : mediaParts) {
            String mimeType = FileTypeDetector.detect(part.getBase64(), part.getMimeType());
            String contentType = mimeType.startsWith("image/") ? "image" : "document";
            contentList.add(ClaudeTextRequest.Content.builder()
                    .type(contentType)
                    .source(ClaudeTextRequest.Content.Source.builder()
                            .type("base64")
                            .mediaType(mimeType)
                            .data(part.getBase64())
                            .build())
                    .build());
        }
        if (prompt != null && !prompt.isBlank()) {
            contentList.add(ClaudeTextRequest.Content.builder()
                    .type("text")
                    .text(prompt)
                    .build());
        }

        ClaudeTextRequest.Message message = ClaudeTextRequest.Message.builder()
                .role("user")
                .content(contentList)
                .build();

        List<ClaudeTextRequest.Tool> tools = null;
        if (aiServiceProperties.getClaude().isWebSearchEnabled()) {
            List<String> allowedCallers = priceLevel <= 2
                    ? List.of(ClaudeTextRequest.ALLOWED_CALLER_DIRECT)
                    : null;
            tools = List.of(ClaudeTextRequest.Tool.builder()
                    .type(ClaudeTextRequest.TOOL_WEB_SEARCH_TYPE)
                    .name(ClaudeTextRequest.TOOL_WEB_SEARCH_NAME)
                    .maxUses(5)
                    .allowedCallers(allowedCallers)
                    .build());
        }

        return ClaudeTextRequest.builder()
                .model(routedModel)
                .system(systemPrompt != null && !systemPrompt.isBlank() ? systemPrompt : null)
                .messages(List.of(message))
                .maxTokens((int) maxResToken)
                .stream(true)
                .tools(tools)
                .build();
    }

    // ========================================
    // Response 변환 (AI Service Response → StreamChunkDTO)
    // ========================================

    /**
     * AI Service별 스트리밍 청크 변환 라우팅
     *
     * @param chunkJson   SSE 청크 JSON 문자열
     * @param serviceName AI 서비스명 ("openai", "gemini", "claude")
     * @return StreamChunkDTO
     */
    public StreamChunkDTO routeStreamChunk(String chunkJson, String serviceName, String routedModel) {
        switch (serviceName.toLowerCase()) {
            case "openai":
                return convertOpenAIChunk(chunkJson);
            case "gemini":
                return convertGeminiChunk(chunkJson, routedModel);
            case "claude":
                return convertClaudeChunk(chunkJson, routedModel);
            default:
                log.error("Unsupported service in stream chunk routing: {}", serviceName);
                throw new BizException(ClientErrorCode.UNSUPPORTED_AI_SERVICE);
        }
    }

    /**
     * OpenAI Responses API 스트리밍 청크를 StreamChunkDTO로 변환
     * <p>
     * 이벤트 타입:
     * - response.created       : 첫 청크 (id, model)
     * - response.output_text.delta : 텍스트 조각 (delta)
     * - response.completed     : 마지막 청크 (usage)
     * - 그 외                  : 무시
     */
    public StreamChunkDTO convertOpenAIChunk(String chunkJson) {
        try {
            JsonNode chunk = mapper.readTree(chunkJson);
            String eventType = chunk.path("type").asText("");

            StreamChunkDTO.StreamChunkDTOBuilder builder = StreamChunkDTO.builder()
                    .timestamp(LocalDateTime.now());

            switch (eventType) {
                case "response.created" -> {
                    JsonNode response = chunk.path("response");
                    builder.content("")
                            .isLast(false)
                            .provider("openai")
                            .model(response.path("model").asText())
                            .responseId(response.path("id").asText());
                }
                case "response.output_text.delta" -> {
                    builder.content(chunk.path("delta").asText(""))
                            .isLast(false);
                }
                case "response.completed" -> {
                    JsonNode response = chunk.path("response");
                    JsonNode usage = response.path("usage");
                    builder.content("")
                            .isLast(true)
                            .provider("openai")
                            .model(response.path("model").asText())
                            .finishReason("stop")
                            .inputTokens(usage.path("input_tokens").asInt(0))
                            .outputTokens(usage.path("output_tokens").asInt(0))
                            .totalTokens(usage.path("total_tokens").asInt(0));
                }
                default -> {
                    builder.content("").isLast(false);
                }
            }

            return builder.build();

        } catch (Exception e) {
            log.error("Failed to parse OpenAI chunk: {}, error={}", chunkJson, e.getMessage());
            throw new BizException(ServerErrorCode.RESPONSE_CONVERSION_ERROR);
        }
    }

    /**
     * Gemini 스트리밍 청크를 StreamChunkDTO로 변환
     *
     * @param chunkJson SSE 청크 JSON 문자열
     * @return StreamChunkDTO (청크 단위)
     */
    public StreamChunkDTO convertGeminiChunk(String chunkJson, String modelName) {
        try {
            JsonNode chunk = mapper.readTree(chunkJson);

            String content = "";
            String finishReason = null;
            boolean isFirstChunk = false;
            boolean isLastChunkByFinishReason = false;

            StreamChunkDTO.StreamChunkDTOBuilder builder = StreamChunkDTO.builder()
                    .timestamp(LocalDateTime.now());

            // candidates 배열에서 첫 번째 candidate 가져오기
            JsonNode candidates = chunk.path("candidates");
            if (!candidates.isMissingNode() && candidates.isArray() && candidates.size() > 0) {
                JsonNode firstCandidate = candidates.get(0);

                // content.parts[0].text 추출
                JsonNode contentNode = firstCandidate.path("content");
                if (!contentNode.isMissingNode()) {
                    JsonNode parts = contentNode.path("parts");
                    if (parts.isArray() && parts.size() > 0) {
                        JsonNode firstPart = parts.get(0);
                        content = firstPart.path("text").asText("");
                    }

                    // 첫 청크 판단 (role 필드 존재 여부)
                    if (contentNode.has("role")) {
                        isFirstChunk = true;
                    }
                }

                // finishReason 확인
                if (firstCandidate.has("finishReason")) {
                    finishReason = firstCandidate.path("finishReason").asText();
                    isLastChunkByFinishReason = true;
                }
            }

            // usageMetadata 처리 (finishReason과 함께 올 때만 최종 토큰 정보로 사용)
            JsonNode usageMetadata = chunk.path("usageMetadata");
            if (!usageMetadata.isMissingNode() && isLastChunkByFinishReason) {
                builder.inputTokens(usageMetadata.path("promptTokenCount").asInt(0))
                        .outputTokens(usageMetadata.path("candidatesTokenCount").asInt(0))
                        .totalTokens(usageMetadata.path("totalTokenCount").asInt(0))
                        .cachedTokens(usageMetadata.path("cachedContentTokenCount").asInt(0));
            }

            // isLast는 finishReason이 있을 때만 true (usageMetadata는 매 청크마다 올 수 있음)
            boolean isLast = isLastChunkByFinishReason;

            builder.content(content)
                    .isLast(isLast);

            // 첫 청크: 메타데이터 포함
            if (isFirstChunk) {
                builder.provider("gemini")
                        .model(modelName);
            }

            // 마지막 청크: finishReason + provider + model 포함
            if (isLast) {
                builder.provider("gemini")
                        .model(modelName);

                if (finishReason != null) {
                    builder.finishReason(finishReason);
                }
            }

            return builder.build();

        } catch (Exception e) {
            log.error("Failed to parse Gemini chunk: {}, error={}", chunkJson, e.getMessage());
            throw new BizException(ServerErrorCode.RESPONSE_CONVERSION_ERROR);
        }
    }

    /**
     * Claude 스트리밍 청크를 StreamChunkDTO로 변환
     * <p>
     * Claude는 여러 이벤트 타입이 있음:
     * - message_start: 메타데이터
     * - content_block_delta: 텍스트 조각
     * - message_delta: usage + stop_reason
     * - message_stop: 종료 신호
     *
     * @param chunkJson SSE 청크 JSON 문자열
     * @param modelName 모델명
     * @return StreamChunkDTO (청크 단위)
     */
    public StreamChunkDTO convertClaudeChunk(String chunkJson, String modelName) {
        try {
            JsonNode chunk = mapper.readTree(chunkJson);
            String eventType = chunk.path("type").asText("").trim().toLowerCase();

            StreamChunkDTO.StreamChunkDTOBuilder builder = StreamChunkDTO.builder()
                    .timestamp(LocalDateTime.now());

            switch (eventType) {
                case "message_start":
                    // 1) 첫 청크: 메타데이터 + input_tokens
                    JsonNode message = chunk.path("message");
                    JsonNode usage = message.path("usage");
                    builder.content("")
                            .isLast(false)
                            .provider("claude")
                            .model(message.path("model").asText())
                            .responseId(message.path("id").asText())
                            .inputTokens(usage.path("input_tokens").asInt(0))
                            .cachedTokens(usage.path("cache_read_input_tokens").asInt(0));
                    break;

                case "content_block_delta":
                    // 3) 실제 텍스트 스트리밍
                    builder.content(chunk.path("delta").path("text").asText(""))
                            .isLast(false);
                    break;

                case "message_delta":
                    // 7) 최종 usage + finishReason + provider + model
                    JsonNode delta = chunk.path("delta");
                    JsonNode usageDelta = chunk.path("usage");

                    int inputTokens = usageDelta.path("input_tokens").asInt(0);
                    int outputTokens = usageDelta.path("output_tokens").asInt(0);

                    builder.content("")
                            .isLast(true)
                            .provider("claude")
                            .model(modelName)
                            .finishReason(delta.path("stop_reason").asText(null))
                            .inputTokens(inputTokens)
                            .outputTokens(outputTokens)
                            .totalTokens(inputTokens + outputTokens);
                    break;

                case "content_block_start":
                case "content_block_stop":
                case "message_stop":
                case "ping":
                    // 2,4,5,6,8) 무시 - 빈 청크 반환
                    builder.content("").isLast(false);
                    break;

                default:
                    log.warn("Unknown Claude event type: {}", eventType);
                    builder.content("").isLast(false);
            }

            return builder.build();
        } catch (Exception e) {
            log.error("Failed to parse Claude chunk: {}, error={}", chunkJson, e.getMessage());
            throw new BizException(ServerErrorCode.RESPONSE_CONVERSION_ERROR);
        }
    }
}
