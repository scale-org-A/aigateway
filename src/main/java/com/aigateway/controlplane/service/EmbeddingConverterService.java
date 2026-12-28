package com.aigateway.controlplane.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.aigateway.controlplane.domain.dto.EmbeddingInBoundDTO;
import com.aigateway.controlplane.domain.dto.EmbeddingResponseDTO;
import com.aigateway.controlplane.domain.gemini.request.BatchEmbedContentsRequest;
import com.aigateway.controlplane.domain.gemini.request.Content;
import com.aigateway.controlplane.domain.gemini.request.EmbedContentRequest;
import com.aigateway.controlplane.domain.gemini.request.Part;
import com.aigateway.controlplane.domain.openai.embedding.request.EmbeddingRequest;
import com.aigateway.controlplane.exception.BizException;
import com.aigateway.controlplane.exception.ClientErrorCode;
import com.aigateway.controlplane.exception.ServerErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;

/**
 * Embedding 전용 Converter
 * - 요청: EmbeddingInBoundDTO → provider별 request DTO
 * - 응답: raw JSON → EmbeddingResponseDTO
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingConverterService {

    private static final ObjectMapper mapper = new ObjectMapper();

    // ========================================
    // Request 변환 (EmbeddingInBoundDTO → provider request DTO)
    // ========================================

    public Mono<Object> convertToEmbeddingRequest(String serviceName, EmbeddingInBoundDTO inbound, String modelCode) {
        return switch (serviceName.toLowerCase()) {
            case "openai" -> Mono.just(convertToOpenAIEmbeddingRequest(inbound, modelCode));
            case "gemini" -> Mono.just(convertToGeminiEmbedRequest(inbound, modelCode));
            default -> {
                log.warn("Unsupported AI service for embedding: {}", serviceName);
                throw new BizException(ClientErrorCode.UNSUPPORTED_AI_SERVICE);
            }
        };
    }

    /**
     * OpenAI Embeddings 요청 변환
     */
    private EmbeddingRequest convertToOpenAIEmbeddingRequest(EmbeddingInBoundDTO inbound, String modelCode) {

        // list에서 content 부분만 추출
        List<String> contents = inbound.getInputs().stream()
                .map(EmbeddingInBoundDTO.EmbeddingItem::getContent)
                .toList();

        return EmbeddingRequest.builder()
                .model(modelCode)
                .input(contents)
                .encodingFormat("float")
                .build();
    }

    /**
     * Gemini EmbedContent 요청 변환
     */
    private BatchEmbedContentsRequest convertToGeminiEmbedRequest(EmbeddingInBoundDTO inbound, String modelCode) {
        List<EmbedContentRequest> requests = inbound.getInputs().stream()
                .map(item -> EmbedContentRequest.builder()
                        .model("models/" + modelCode)
                        .content(Content.builder()
                                .parts(List.of(Part.builder().text(item.getContent()).build()))
                                .build())
                        .build())
                .toList();

        return BatchEmbedContentsRequest.builder()
                .requests(requests)
                .build();
    }

    // ========================================
    // Response 변환 (raw JSON → EmbeddingResponseDTO)
    // ========================================

    public EmbeddingResponseDTO convertEmbeddingResponse(String serviceName, EmbeddingInBoundDTO inBound, String rawJson, String modelCode) {
        return switch (serviceName.toLowerCase()) {
            case "openai" -> convertOpenAIEmbeddingResponse(inBound, rawJson, modelCode);
            case "gemini" -> convertGeminiEmbedResponse(inBound, rawJson, modelCode);
            default -> {
                log.error("Unsupported AI service in embedding response conversion: {}", serviceName);
                throw new BizException(ClientErrorCode.UNSUPPORTED_AI_SERVICE);
            }
        };
    }

    /**
     * OpenAI Embeddings 응답 파싱
     * 응답 구조: { data: [{ embedding: [float...], index }], model, usage: { prompt_tokens } }
     * - data 배열 순회, index로 inBound.inputs에서 itemId 매핑
     */
    private EmbeddingResponseDTO convertOpenAIEmbeddingResponse(EmbeddingInBoundDTO inBound, String rawJson, String modelCode) {
        try {
            JsonNode root = mapper.readTree(rawJson);
            JsonNode dataArray = root.path("data");

            List<EmbeddingResponseDTO.EmbeddingResult> results = new ArrayList<>();
            for (JsonNode dataNode : dataArray) {
                int index = dataNode.path("index").asInt();
                String itemId = inBound.getInputs().get(index).getItemId();

                List<Float> vector = new ArrayList<>();
                for (JsonNode val : dataNode.path("embedding")) {
                    vector.add((float) val.asDouble());
                }
                results.add(EmbeddingResponseDTO.EmbeddingResult.builder()
                        .itemId(itemId)
                        .embedding(vector)
                        .build());
            }

            return EmbeddingResponseDTO.builder()
                    .results(results)
                    .model(root.path("model").asText(modelCode))
                    .inputTokens(root.path("usage").path("prompt_tokens").asInt(0))
                    .build();

        } catch (Exception e) {
            log.error("Failed to parse OpenAI embedding response: {}", e.getMessage());
            throw new BizException(ServerErrorCode.RESPONSE_CONVERSION_ERROR);
        }
    }

    /**
     * Gemini batchEmbedContents 응답 파싱
     * 응답 구조: { embeddings: [{ values: [float...] }] }
     * - embeddings 배열 순회, 순서(index) 기반으로 inBound.inputs에서 itemId 매핑
     * - 토큰 정보 미제공 (Gemini API 미지원)
     */
    private EmbeddingResponseDTO convertGeminiEmbedResponse(EmbeddingInBoundDTO inBound, String rawJson, String modelCode) {
        try {
            JsonNode root = mapper.readTree(rawJson);
            JsonNode embeddingsArray = root.path("embeddings");

            List<EmbeddingResponseDTO.EmbeddingResult> results = new ArrayList<>();
            for (int i = 0; i < embeddingsArray.size(); i++) {
                String itemId = inBound.getInputs().get(i).getItemId();

                List<Float> vector = new ArrayList<>();
                for (JsonNode val : embeddingsArray.get(i).path("values")) {
                    vector.add((float) val.asDouble());
                }
                results.add(EmbeddingResponseDTO.EmbeddingResult.builder()
                        .itemId(itemId)
                        .embedding(vector)
                        .build());
            }

            return EmbeddingResponseDTO.builder()
                    .results(results)
                    .model(modelCode)
                    .inputTokens(null)
                    .build();

        } catch (Exception e) {
            log.error("Failed to parse Gemini embedding response: {}", e.getMessage());
            throw new BizException(ServerErrorCode.RESPONSE_CONVERSION_ERROR);
        }
    }
}