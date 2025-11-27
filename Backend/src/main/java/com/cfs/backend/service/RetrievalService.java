package com.cfs.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RetrievalService {

    private final MilvusAdapter milvusAdapter;
    private final WebClient webClient;
    private final ObjectMapper mapper;

    @Value("${ollama.embedding-url:http://localhost:11434/api/embeddings}")
    private String ollamaEmbeddingUrl;


    @Value("${ollama.chat-model:llama3.1}")
    private String embeddingModel;

    public RetrievalService(MilvusAdapter milvusAdapter) {
        this.milvusAdapter = milvusAdapter;
        this.webClient = WebClient.builder().build();
        this.mapper = new ObjectMapper();
    }

    public List<MilvusAdapter.SearchResult> retrieve(String query, int topK) {
        float[] queryEmbedding = generateEmbedding(query);

        if (queryEmbedding == null || queryEmbedding.length == 0) {
            System.err.println("Failed to generate embedding. Returning empty results.");
            return new ArrayList<>();
        }

        List<Float> embeddingList = new ArrayList<>();
        for (float f : queryEmbedding) {
            embeddingList.add(f);
        }

        return milvusAdapter.search(embeddingList, topK);
    }

    private float[] generateEmbedding(String text) {
        try {
            Map<String, Object> request = new HashMap<>();
            request.put("model", embeddingModel);
            request.put("prompt", text);

            String jsonBody = mapper.writeValueAsString(request);

            String responseString = webClient.post()
                    .uri(ollamaEmbeddingUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(jsonBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (responseString != null) {
                JsonNode root = mapper.readTree(responseString);
                if (root.has("embedding")) {
                    JsonNode arr = root.get("embedding");
                    float[] embedding = new float[arr.size()];
                    for (int i = 0; i < arr.size(); i++) {
                        embedding[i] = (float) arr.get(i).asDouble();
                    }
                    return embedding;
                }
            }
        } catch (Exception e) {
            System.err.println("Embedding Error: " + e.getMessage());
            e.printStackTrace();
        }
        return new float[0];
    }

    public String buildPrompt(String query, List<MilvusAdapter.SearchResult> results) {
        StringBuilder context = new StringBuilder();
        for (MilvusAdapter.SearchResult res : results) {
            // Updated to use record accessor method .text()
            context.append("- ").append(res.text()).append("\n");
        }

        return String.format("""
            You are a helpful legal assistant. Use the provided context to answer the question.
            
            Context:
            %s
            
            Question: %s
            """, context.toString(), query);
    }
}