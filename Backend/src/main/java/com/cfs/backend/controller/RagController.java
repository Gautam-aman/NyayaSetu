package com.cfs.backend.controller;

import co.elastic.clients.elasticsearch.esql.QueryRequest;
import co.elastic.clients.elasticsearch.sql.QueryResponse;
import com.cfs.backend.service.MilvusAdapter;
import com.cfs.backend.service.RetrievalService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/v1/rag")
public class RagController {

    private final RetrievalService retrievalService;
    private final WebClient webClient;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${openai.apiKey}")
    private String openaiKey;


    public RagController(RetrievalService retrievalService, WebClient webClient){
        this.retrievalService = retrievalService;
        this.webClient = webClient;
    }

    @PostMapping("/query")
    public Object query(@RequestBody QueryRequest req){
        List<MilvusAdapter.SearchResult> results = retrievalService.retrieve(req.getQuery(), 5);
        // 2) build prompt
        String prompt = retrievalService.buildPrompt(req.getQuery(), results);
        // 3) call OpenAI chat/completion
        var body = mapper.createObjectNode();
        body.put("model", "gpt-4o-mini");
        body.put("messages", mapper.createArrayNode().add(mapper.createObjectNode().put("role","user").put("content", prompt)));

        JsonNode resp = webClient.post()
                .uri("https://api.openai.com/v1/chat/completions")
                .header("Authorization", "Bearer " + openaiKey)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block(Duration.ofSeconds(30));

        String answer = resp.get("choices").get(0).get("message").get("content").asText();

        return new QueryResponse(answer, results);
    }

    public static class QueryRequest{ private String query; public String getQuery(){return query;}
        public void setQuery(String q){this.query=q;} }
    public static class QueryResponse{
        public String answer; public List<MilvusAdapter.SearchResult> sources;
        public QueryResponse(String a, List<MilvusAdapter.SearchResult> s){this.answer=a; this.sources=s;} }

}
