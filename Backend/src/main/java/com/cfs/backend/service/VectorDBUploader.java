package com.cfs.backend.service;

import com.cfs.backend.model.EmbeddingRecord;
import com.fasterxml.jackson.databind.ObjectMapper;

public class VectorDBUploader {
    private static final String COLLECTION_URL = "http://localhost:8000/api/v1/chroma/collections/judgements/upsert";

    public static void upload(EmbeddingRecord record) throws Exception {

        ObjectMapper mapper = new ObjectMapper();
        CloseableHttpClient client = HttpClients.createDefault();

        HttpPost post = new HttpPost(COLLECTION_URL);

        // Vector payload for Chroma
        String json = mapper.writeValueAsString(Collections.singletonList(record));

        post.setEntity(new StringEntity(json));
        post.setHeader("Content-Type", "application/json");

        client.execute(post);
        client.close();
    }
}
