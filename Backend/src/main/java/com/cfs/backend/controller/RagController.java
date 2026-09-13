package com.cfs.backend.controller;

import com.cfs.backend.service.MilvusAdapter;
import com.cfs.backend.service.RetrievalService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/v1/rag")
@Slf4j
public class RagController {

    private final RetrievalService retrievalService;
    private final WebClient webClient;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${ollama.base-url:http://127.0.0.1:11434}")
    private String ollamaBaseUrl;

    @Value("${ollama.chat-model:llama3.1}")
    private String ollamaModel;

    public RagController(RetrievalService retrievalService) {
        this.retrievalService = retrievalService;

        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofMinutes(5));

        this.webClient = WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
                .build();
    }

    @PostConstruct
    public void init() {
        if (this.ollamaModel == null || this.ollamaModel.trim().isEmpty()) {
            log.warn("⚠ Ollama model was empty/null. Defaulting to 'llama3.1'");
            this.ollamaModel = "llama3.1";
        }

        if (this.ollamaBaseUrl.endsWith("/")) {
            this.ollamaBaseUrl = this.ollamaBaseUrl.substring(0, this.ollamaBaseUrl.length() - 1);
        }
        log.info(" RagController config: BaseUrl='{}', Model='{}'", this.ollamaBaseUrl, this.ollamaModel);
    }

    @PostMapping("/query")
    public Mono<QueryResponse> query(@RequestBody(required = false) QueryRequest req) {
        if (req == null || req.getQuery() == null || req.getQuery().trim().isEmpty()) {
            return Mono.just(new QueryResponse("Please provide a valid question or legal situation to analyze.", List.of()));
        }

        String userQuery = req.getQuery().trim();
        log.info("1. Received Query: '{}'", userQuery);

        return Mono.fromCallable(() -> {
                    long startTime = System.currentTimeMillis();
                    List<MilvusAdapter.SearchResult> results = retrievalService.retrieve(userQuery, 5);
                    log.info("2. Retrieval took: {} ms, found {} matches", System.currentTimeMillis() - startTime, results.size());
                    return results;
                })
                .flatMap(results -> {
                    if (results.isEmpty()) {
                        return Mono.just(new QueryResponse(
                                "No relevant court judgment excerpts were found in the database for this query. " +
                                "Please upload the judgment PDF in the Evidence Ingestion tab so it can be indexed.",
                                List.of()
                        ));
                    }

                    String prompt = retrievalService.buildPrompt(userQuery, results);

                    return callOllamaGenerate(prompt)
                            .map(answer -> new QueryResponse(answer, results))
                            .onErrorResume(e -> {
                                log.error("Error generating answer from LLM: {}", e.getMessage());
                                return Mono.just(new QueryResponse(
                                        "Could not generate AI summary (LLM service error: " + e.getMessage() + "). " +
                                        "However, " + results.size() + " relevant citation exhibit(s) were successfully retrieved from the court records below.",
                                        results
                                ));
                            });
                });
    }

    private Mono<String> callOllamaGenerate(String prompt) {
        try {
            // 1. Prepare the Model Name
            String actualModel = (this.ollamaModel != null && !this.ollamaModel.isBlank())
                    ? this.ollamaModel
                    : "llama3.1";

            // 2. Build JSON using your existing mapper
            var bodyNode = mapper.createObjectNode();
            bodyNode.put("model", actualModel);
            bodyNode.put("prompt", prompt);
            bodyNode.put("stream", false);

            // 3. FORCE serialization to String here.
            // This ensures WebClient doesn't mess up the JSON structure.
            String jsonPayload = mapper.writeValueAsString(bodyNode);

            String finalUrl = this.ollamaBaseUrl + "/api/generate";

            // Debug Log: Now you can see EXACTLY what is being sent
            log.debug("3. Payload content: {}", jsonPayload);
            log.info("3. Sending to Ollama [{}]: Model='{}'", finalUrl, actualModel);

            return webClient.post()
                    .uri(finalUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(jsonPayload) // ⬅️ Send String, not ObjectNode
                    .retrieve()
                    .bodyToMono(String.class)
                    .map(responseString -> {
                        try {
                            JsonNode root = mapper.readTree(responseString);
                            if (root.has("response")) {
                                return root.get("response").asText();
                            }
                            return "Ollama returned unexpected JSON: " + responseString;
                        } catch (Exception e) {
                            throw new RuntimeException("JSON Parse Error", e);
                        }
                    })
                    .onErrorResume(WebClientResponseException.class, ex -> {
                        log.error("❌ Ollama Error: {} - {}", ex.getStatusCode(), ex.getResponseBodyAsString());
                        return Mono.error(new RuntimeException("Ollama Error: " + ex.getResponseBodyAsString()));
                    });

        } catch (Exception e) {
            return Mono.error(e);
        }
    }

    @Data
    public static class QueryRequest {
        private String query;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QueryResponse {
        private String answer;
        private List<MilvusAdapter.SearchResult> sources;
    }
}