package com.cfs.backend.service;

import com.cfs.backend.entitites.Chunk;
import com.cfs.backend.entitites.Document;
import com.cfs.backend.repo.ChunkRepo;
import com.cfs.backend.repo.DocumentRepo;
import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
public class IngestWorker {

    private static final Logger log = LoggerFactory.getLogger(IngestWorker.class);
    private final DocumentRepo documentRepo;
    private final ChunkRepo chunkRepo;
    private final EmbeddingService embeddingService;
    private final Tika tika = new Tika();

    public IngestWorker(DocumentRepo documentRepo, ChunkRepo chunkRepo, EmbeddingService embeddingService) {
        this.documentRepo = documentRepo;
        this.chunkRepo = chunkRepo;
        this.embeddingService = embeddingService;
        tika.setMaxStringLength(10 * 1024 * 1024);
    }

    @Async
    public void processDocumentAsync(Long id, String filePath) {
        Document doc = documentRepo.findById(id).orElse(null);
        if (doc == null) {
            return;
        }

        try {
            doc.setStatus("PROCESSING");
            documentRepo.save(doc);

            String text = extractText(filePath);

            if (text == null || text.trim().isEmpty()) {
                throw new IOException("No text extracted.");
            }

            List<String> textChunks = chunkText(text, 800, 200);
            List<Chunk> chunkList = new ArrayList<>();

            for (int i = 0; i < textChunks.size(); i++) {
                Chunk c = new Chunk();
                c.setDocumentId(id);
                c.setChunkIndex(i);
                c.setText(textChunks.get(i));

                int startChar = i * 600;
                c.setCharStart((Integer) startChar);
                c.setCharEnd((Integer) (startChar + textChunks.get(i).length()));

                chunkRepo.save(c);
                chunkList.add(c);
            }

            int embeddedCount = embeddingService.embedAndStoreChunks(chunkList);

            if (!chunkList.isEmpty() && embeddedCount == 0) {
                doc.setStatus("FAILED");
                doc.setErrorMessage("Text extracted, but vector embedding failed. Ensure Ollama and Milvus are running.");
            } else {
                doc.setStatus("COMPLETED");
                doc.setErrorMessage(null);
            }
            documentRepo.save(doc);

        } catch (Exception ex) {
            log.error("Error processing document", ex);
            doc.setStatus("FAILED");
            doc.setErrorMessage(ex.getMessage() != null ? ex.getMessage() : "Unknown processing error");
            documentRepo.save(doc);
        }
    }

    private List<String> chunkText(String text, int chunkTokens, int overlap) {
        String[] words = text.split("\\s+");
        List<String> chunks = new ArrayList<>();

        int step = Math.max(1, chunkTokens - overlap);

        for (int i = 0; i < words.length; i += step) {
            int end = Math.min(words.length, i + chunkTokens);
            String chunk = String.join(" ", Arrays.copyOfRange(words, i, end));
            chunks.add(chunk);
        }
        return chunks;
    }

    private String extractText(String filePath) throws IOException {
        File file = new File(filePath);
        String text = null;

        try {
            text = tika.parseToString(file);
        } catch (Exception e) {
            log.warn("Tika parsing encountered an error: {}", e.getMessage());
        }

        if (looksLikeScanned(text)) {
            try {
                ITesseract tesseract = new Tesseract();
                String ocrText = tesseract.doOCR(file);
                if (ocrText != null && !ocrText.trim().isEmpty()) {
                    return ocrText;
                }
            } catch (Throwable t) {
                log.warn("Tess4J OCR unavailable or failed ({}), falling back to native extracted text", t.getMessage());
            }
        }
        return text;
    }

    private boolean looksLikeScanned(String text) {
        return text == null || text.trim().length() < 200;
    }
}