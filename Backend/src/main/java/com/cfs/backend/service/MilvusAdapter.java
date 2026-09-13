package com.cfs.backend.service;

import com.cfs.backend.entitites.Chunk;
import com.cfs.backend.repo.ChunkRepo;
import io.milvus.client.MilvusServiceClient;
import io.milvus.grpc.*;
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
    private final MilvusServiceClient client;

    private static final String COLLECTION = "nyaysetu";
    private static final int VECTOR_DIM = 768;
    private static final int MAX_TEXT_LENGTH = 65535;

    public MilvusAdapter(ChunkRepo chunkRepo, MilvusServiceClient client) {
        this.chunkRepo = chunkRepo;
        this.client = client;
    }

    @PostConstruct
    public void init() {
        try {
            log.info("Checking Milvus connection and collection schema...");
            initializeCollection();
        } catch (Exception e) {
            log.warn("⚠ Milvus initial connection deferred: {}", e.getMessage());
        }
    }

    public synchronized void initializeCollection() {
        if (client == null) {
            log.error("Milvus client is null. Cannot initialize collection.");
            return;
        }

        try {
            R<Boolean> exists = client.hasCollection(
                    HasCollectionParam.newBuilder().withCollectionName(COLLECTION).build()
            );

            if (exists != null && exists.getData() != null && exists.getData()) {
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
                            .withMaxLength(MAX_TEXT_LENGTH)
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
        } catch (Exception e) {
            log.error("Failed to initialize Milvus collection: {}", e.getMessage());
        }
    }

    public void insertVector(List<Float> vector, Chunk chunk) {
        if (client == null) {
            log.error("Milvus client is null. Cannot insert vector.");
            return;
        }

        try {
            String safeText = chunk.getText() != null ? chunk.getText() : "";
            if (safeText.length() > MAX_TEXT_LENGTH) {
                safeText = safeText.substring(0, MAX_TEXT_LENGTH - 100);
            }

            List<InsertParam.Field> fields = new ArrayList<>();
            fields.add(new InsertParam.Field("docId", List.of(chunk.getDocumentId() != null ? chunk.getDocumentId() : 0L)));
            fields.add(new InsertParam.Field("chunkIndex", List.of(chunk.getChunkIndex() != null ? chunk.getChunkIndex() : 0)));
            fields.add(new InsertParam.Field("text", List.of(safeText)));
            fields.add(new InsertParam.Field("embedding", List.of(vector)));

            InsertParam insert = InsertParam.newBuilder()
                    .withCollectionName(COLLECTION)
                    .withFields(fields)
                    .build();

            R<MutationResult> result = client.insert(insert);

            if (result == null || result.getStatus() != R.Status.Success.getCode()) {
                log.error(" Insert error: {}", result != null ? result.getMessage() : "Unknown error");
                return;
            }

            if (result.getData() != null && result.getData().getIDs() != null
                    && result.getData().getIDs().getIntId() != null
                    && result.getData().getIDs().getIntId().getDataCount() > 0) {
                Long milvusId = result.getData().getIDs().getIntId().getData(0);
                chunk.setVectorId(String.valueOf(milvusId));
                chunkRepo.save(chunk);
                log.debug("Vector stored for chunk {} → Milvus ID {}", chunk.getChunkIndex(), milvusId);
            }
        } catch (Exception e) {
            log.error("Exception during Milvus insert: {}", e.getMessage(), e);
        }
    }

    public List<SearchResult> search(List<Float> embedding, int topK) {
        if (client == null || embedding == null || embedding.isEmpty()) {
            return List.of();
        }

        try {
            SearchParam param = SearchParam.newBuilder()
                    .withCollectionName(COLLECTION)
                    .withMetricType(MetricType.COSINE)
                    .withVectorFieldName("embedding")
                    .withTopK(topK)
                    .withVectors(List.of(embedding))
                    .withParams("{\"nprobe\": 16}")
                    .withOutFields(List.of("docId", "chunkIndex", "text"))
                    .build();

            var resp = client.search(param);

            if (resp == null || resp.getStatus() != R.Status.Success.getCode()
                    || resp.getData() == null
                    || resp.getData().getResults() == null
                    || resp.getData().getResults().getNumQueries() == 0) {
                return List.of();
            }

            SearchResultsWrapper wrapper = new SearchResultsWrapper(resp.getData().getResults());
            List<SearchResultsWrapper.IDScore> scores = wrapper.getIDScore(0);

            if (scores == null) {
                return List.of();
            }

            return scores.stream().map(result -> {
                Long docId = result.get("docId") != null ? ((Number) result.get("docId")).longValue() : null;
                Integer chunkIndex = result.get("chunkIndex") != null ? ((Number) result.get("chunkIndex")).intValue() : null;
                String text = result.get("text") != null ? result.get("text").toString() : "";
                Float score = result.getScore();

                return new SearchResult(docId, chunkIndex, text, score);
            }).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Milvus search exception: {}", e.getMessage());
            return List.of();
        }
    }

    public record SearchResult(Long docId, Integer chunkIndex, String text, Float score) {}
}