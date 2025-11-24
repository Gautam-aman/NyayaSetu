package com.cfs.backend.service;

import com.cfs.backend.repo.ChunkRepo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RetrievalService {

    private final MilvusAdapter milvusAdapter;
    private final ChunkRepo chunkRepo;
    private final EmbeddingService embeddingService;

    public RetrievalService(ChunkRepo chunkRepo, MilvusAdapter milvusAdapter, EmbeddingService embeddingService) {
        this.milvusAdapter = milvusAdapter;
        this.chunkRepo = chunkRepo;
        this.embeddingService = embeddingService;
    }

    public List<MilvusAdapter.SearchResult> retrieve(String query , int topK){
        float[] qVec = embedQuery(query);
        List<MilvusAdapter.SearchResult> searchResults = milvusAdapter.search(qVec, topK);
        return searchResults;
    }

    private float[] embedQuery(String query){
        return new float[1536];
    }

    public String buildPrompt(String userQuery, List<MilvusAdapter.SearchResult> results){
        StringBuilder sb = new StringBuilder();
        sb.append("You are a legal research assistant. Use ONLY the following sources to answer.\n");
        sb.append("Query: \"" + userQuery + "\"\n\n");
        for (int i = 0; i < results.size(); i++){
            var r = results.get(i);
            sb.append(String.format("[S%d] (doc:%s chunk:%s) %s\n\n", i+1, r.vectorId, r.chunkId, trim(r.text, 800)));
        }
        sb.append("Task: Provide a concise answer and cite sources like [S1]. If not found, say 'not found'.\n");
        return sb.toString();
    }

    private String trim(String t, int max)
    { return t.length() <= max ? t : t.substring(0, max) + "..."; }
}



