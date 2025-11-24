package com.cfs.backend.service;

import com.cfs.backend.entitites.Chunk;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.eclipse.jetty.util.ajax.JSON;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

import static co.elastic.clients.elasticsearch.snapshot.SnapshotSort.Duration;


@Service
public class EmbeddingService {

    private final WebClient webClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final MilvusAdapter milvusAdapter;

    @Value("${openai.apiKey}")
    private String OpenAiKey;

    public EmbeddingService(WebClient webClient , MilvusAdapter milvusAdapter){
        this.webClient = webClient;
        this.milvusAdapter = milvusAdapter;
    }

    public void embedAndStoreChunks(List<Chunk> chunkList) {

        try{
            int batchSize = 16;
            for(int i = 0; i < batchSize; i+=batchSize){
                List<Chunk> batch = chunkList.subList(i, Math.min(i + batchSize, chunkList.size()));
                List<String> inputs = batch.stream().map(Chunk::getText).collect(Collectors.toList());
                JsonNode resp = callOpenAiEmbeddings(inputs);
                for(int j =0 ; j < batchSize ; j++){
                    JsonNode vecNode = resp.get("data").get(j).get("embedding");
                    float[] vec = new float[vecNode.size()];
                    for (int k = 0; k < vecNode.size(); k++) vec[k] = (float) vecNode.get(k).asDouble();
                    String vectorId = milvusAdapter.insertVector(vec, batch.get(j));
                    batch.get(j).setVectorId(vectorId);
                }
            }
        }
        catch (Exception e){
            e.printStackTrace();
        }

    }

    private JsonNode callOpenAiEmbeddings(List<String> inputs) {
        try{
            var body = objectMapper.createObjectNode();
            body.put("model", "text-embedding-3-small");
            body.set("input", objectMapper.valueToTree(inputs));
            var resp = webClient.post()
                    .uri("https://api.openai.com/v1/embeddings")
                    .header("Authorization", "Bearer " + OpenAiKey)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block(java.time.Duration.ofSeconds(30));
            return resp;
        }catch (Exception e){
            throw new RuntimeException(e);
        }
    }
}
