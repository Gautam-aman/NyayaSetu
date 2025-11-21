package com.cfs.backend.service;

import com.cfs.backend.loader.JsonCaseLoader;
import com.cfs.backend.model.CaseDocument;
import com.cfs.backend.model.Chunk;
import com.cfs.backend.model.EmbeddingRecord;

import java.io.File;
import java.util.List;

public class EmbeddingPipeline {
    private final EmbeddingModel embeddingService;

    public EmbeddingPipeline(EmbeddingModel embeddingService) {
        this.embeddingService = embeddingService;
    }

    public void run() throws Exception {

        File folder = new File("data-final");

        for (File file : folder.listFiles()) {

            CaseDocument doc = JsonCaseLoader.load(file.getAbsolutePath());
            System.out.println("Processing case: " + doc.getCase_id());

            for (Chunk c : doc.getChunks()) {

                List<Double> emb = embeddingService.embed(c.getText());

                EmbeddingRecord rec = new EmbeddingRecord();
                rec.setChunk_id(c.getChunk_id());
                rec.setEmbedding(emb);
                rec.setMetadata(doc.getMetadata());
                rec.setText(c.getText());

                VectorDBUploader.upload(rec);
            }
        }
    }
}
