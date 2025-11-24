package com.cfs.backend.service;


import com.cfs.backend.entitites.Chunk;
import io.milvus.client.MilvusClient;
import org.springframework.stereotype.Component;

import javax.naming.directory.SearchResult;
import java.util.*;

@Component
public class MilvusAdapter {

    private final MilvusClient milvusClient;
    private final String collectionName = "legal_chunks";

    public MilvusAdapter(MilvusClient milvusClient) {
        this.milvusClient = milvusClient;
    }

    public String insertVector(float[] vec, Chunk chunk) {
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Object> row = new HashMap<>();
        row.put("text", chunk.getText());
        row.put("documentId", chunk.getDocumentId());
        row.put("chunkIndex", chunk.getChunkIndex());
        return  UUID.randomUUID().toString();
    }

    public List<SearchResult> search(float[] queryVector, int topK){
        return Collections.emptyList();
    }

    public static class SearchResult{
        public String vectorId;
        public float score;
        public long chunkId;
        public String text;
    }


}
