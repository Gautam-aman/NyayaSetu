package com.cfs.backend.service;

import com.cfs.backend.entitites.Chunk;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class EmbeddingService {

    private final WebClient webClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final MilvusAdapter milvusAdapter;

    @Value("${ollama.embedding-url:http://localhost:11434/api/embeddings}")
    private String apiUrl;

    @Value("${ollama.embedding-model:nomic-embed-text}")
    private String modelName;

    public EmbeddingService(WebClient webClient, MilvusAdapter milvusAdapter) {
        this.webClient = webClient;
        this.milvusAdapter = milvusAdapter;
    }

    public int embedAndStoreChunks(List<Chunk> chunkList) {
        log.info(" Starting embedding for {} chunks...", chunkList.size());
        int successCount = 0;

        for (Chunk chunk : chunkList) {
            try {
                String text = chunk.getText();
                if (text == null || text.trim().isEmpty()) continue;

                List<Float> vector = callEmbeddingApi(text);

                if (!vector.isEmpty()) {
                    milvusAdapter.insertVector(vector, chunk);
                    successCount++;
                }

            } catch (Exception e) {
                log.error(" Failed to process chunk index {}: {}", chunk.getChunkIndex(), e.getMessage());
            }
        }
        log.info("✅ Ingestion Complete. Successfully stored {}/{} chunks.", successCount, chunkList.size());
        return successCount;
    }

    private List<Float> callEmbeddingApi(String text) {
        try {

            Map<String, Object> request = new HashMap<>();
            request.put("model", modelName);
            request.put("prompt", text);

            String jsonBody = objectMapper.writeValueAsString(request);

            String responseString = webClient.post()
                    .uri(apiUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(jsonBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(60))
                    .block();

            if (responseString != null) {
                JsonNode root = objectMapper.readTree(responseString);
                if (root.has("embedding")) {
                    JsonNode arr = root.get("embedding");
                    List<Float> vector = new ArrayList<>();
                    for (JsonNode val : arr) {
                        vector.add((float) val.asDouble());
                    }
                    return vector;
                }
            }
        } catch (Exception e) {
            log.warn("Embedding failed for text segment: {}", text.substring(0, Math.min(text.length(), 50)));
        }
        return new ArrayList<>();
    }
}