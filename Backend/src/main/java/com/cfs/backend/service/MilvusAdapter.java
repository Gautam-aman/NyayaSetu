package com.cfs.backend.service;

import com.cfs.backend.entitites.Chunk;
import com.cfs.backend.repo.ChunkRepo;
import io.milvus.client.MilvusServiceClient;
import io.milvus.grpc.*;
import io.milvus.param.ConnectParam;
import io.milvus.param.MetricType;
import io.milvus.param.R;
import io.milvus.param.collection.*;
import io.milvus.param.dml.InsertParam;
import io.milvus.param.dml.SearchParam;
import io.milvus.param.index.CreateIndexParam;
import io.milvus.param.IndexType;
import io.milvus.response.SearchResultsWrapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class MilvusAdapter {

    private final ChunkRepo chunkRepo;
    private MilvusServiceClient client;

    private static final String HOST = "localhost";
    private static final int PORT = 19530;
    private static final String COLLECTION = "nyaysetu";

    // Nomic Embed Text uses 768 dimensions
    private static final int VECTOR_DIM = 768;

    public MilvusAdapter(ChunkRepo chunkRepo) {
        this.chunkRepo = chunkRepo;
    }

    @PostConstruct
    public void connect() {
        try {
            client = new MilvusServiceClient(
                    ConnectParam.newBuilder().withHost(HOST).withPort(PORT).build()
            );
            log.info(" Connected to Milvus");
            initializeCollection();
        } catch (Exception e) {
            log.error("Milvus connection failed: {}", e.getMessage());
        }
    }

    private void initializeCollection() {
        R<Boolean> exists = client.hasCollection(
                HasCollectionParam.newBuilder().withCollectionName(COLLECTION).build()
        );

        if (exists.getData()) {
            client.loadCollection(
                    LoadCollectionParam.newBuilder().withCollectionName(COLLECTION).build()
            );
            log.info("📌 Collection exists — loaded");
            return;
        }

        log.info("⚠ Collection missing — creating...");

        CollectionSchemaParam schema = CollectionSchemaParam.newBuilder()
                .addFieldType(FieldType.newBuilder()
                        .withName("id")
                        .withDataType(DataType.Int64)
                        .withPrimaryKey(true)
                        .withAutoID(true)
                        .build())
                .addFieldType(FieldType.newBuilder()
                        .withName("docId")
                        .withDataType(DataType.Int64)
                        .build())
                .addFieldType(FieldType.newBuilder()
                        .withName("chunkIndex")
                        .withDataType(DataType.Int32)
                        .build())
                .addFieldType(FieldType.newBuilder()
                        .withName("text")
                        .withDataType(DataType.VarChar)
                        .withMaxLength(5000)
                        .build())
                .addFieldType(FieldType.newBuilder()
                        .withName("embedding")
                        .withDataType(DataType.FloatVector)
                        .withDimension(VECTOR_DIM)
                        .build())
                .build();

        client.createCollection(
                CreateCollectionParam.newBuilder()
                        .withCollectionName(COLLECTION)
                        .withSchema(schema)
                        .build()
        );

        client.createIndex(
                CreateIndexParam.newBuilder()
                        .withCollectionName(COLLECTION)
                        .withFieldName("embedding")
                        .withMetricType(MetricType.COSINE)
                        .withIndexType(IndexType.IVF_FLAT)
                        .withExtraParam("{\"nlist\": 128}")
                        .build()
        );

        client.loadCollection(
                LoadCollectionParam.newBuilder().withCollectionName(COLLECTION).build()
        );

        log.info(" Collection created + indexed + loaded");
    }

    public void insertVector(List<Float> vector, Chunk chunk) {
        List<InsertParam.Field> fields = new ArrayList<>();
        fields.add(new InsertParam.Field("docId", List.of(chunk.getDocumentId())));
        fields.add(new InsertParam.Field("chunkIndex", List.of(chunk.getChunkIndex())));
        fields.add(new InsertParam.Field("text", List.of(chunk.getText())));
        fields.add(new InsertParam.Field("embedding", List.of(vector)));

        InsertParam insert = InsertParam.newBuilder()
                .withCollectionName(COLLECTION)
                .withFields(fields)
                .build();

        R<MutationResult> result = client.insert(insert);

        if (result.getStatus() != R.Status.Success.getCode()) {
            log.error(" Insert error: {}", result.getMessage());
            return;
        }

        // Get ID from Milvus response
        Long milvusId = result.getData().getIDs().getIntId().getData(0);
        chunk.setVectorId(String.valueOf(milvusId));
        chunkRepo.save(chunk);

        log.debug("Vector stored for chunk {} → Milvus ID {}", chunk.getChunkIndex(), milvusId);
    }

    public List<SearchResult> search(List<Float> embedding, int topK) {
        SearchParam param = SearchParam.newBuilder()
                .withCollectionName(COLLECTION)
                .withMetricType(MetricType.COSINE)
                .withVectorFieldName("embedding")
                .withTopK(topK)
                .withVectors(List.of(embedding))
                .withOutFields(List.of("docId", "chunkIndex", "text"))
                .build();

        var resp = client.search(param);

        if (resp.getData() == null || resp.getData().getResults().getNumQueries() == 0) {
            return List.of();
        }

        SearchResultsWrapper wrapper = new SearchResultsWrapper(resp.getData().getResults());
        List<SearchResultsWrapper.IDScore> scores = wrapper.getIDScore(0);

        return scores.stream().map(result -> {
            Long docId = result.get("docId") != null ? ((Number) result.get("docId")).longValue() : null;
            Integer chunkIndex = result.get("chunkIndex") != null ? ((Number) result.get("chunkIndex")).intValue() : null;
            String text = result.get("text") != null ? result.get("text").toString() : "";
            Float score = result.getScore();

            return new SearchResult(docId, chunkIndex, text, score);
        }).collect(Collectors.toList());
    }

    public record SearchResult(Long docId, Integer chunkIndex, String text, Float score) {}
}