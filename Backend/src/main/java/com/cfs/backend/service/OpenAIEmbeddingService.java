package com.cfs.backend.service;

import com.openai.client.OpenAI;
import com.openai.models.CreateEmbeddingRequest;
import com.openai.models.CreateEmbeddingResponse;

import java.util.List;

public class OpenAIEmbeddingService implements EmbeddingModel {

    private final OpenAI client;

    public OpenAIEmbeddingService(String apiKey) {
        this.client = OpenAI.builder()
                .apiKey(apiKey)
                .build();
    }

    @Override
    public List<Double> embed(String text) throws Exception {

        CreateEmbeddingRequest request = CreateEmbeddingRequest.builder()
                .model("text-embedding-3-large")
                .input(List.of(text))
                .build();

        CreateEmbeddingResponse res = client.embeddings().create(request);

        return res.data().get(0).embedding();
    }
}
