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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class IngestWorker {

    private static final Logger log = LoggerFactory.getLogger(IngestWorker.class);
    private final DocumentRepo documentRepo;
    private final ChunkRepo chunkRepo;
    private final EmbeddingService embeddingService;
    private final Tika tika = new Tika();

    // Folder containing eng.traineddata. Empty = Tess4J's default lookup (TESSDATA_PREFIX).
    @Value("${nyaysetu.ocr.tessdata-path:${TESSDATA_PREFIX:}}")
    private String tessDataPath;

    @Value("${nyaysetu.ocr.language:eng}")
    private String ocrLanguage;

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

            List<TextSpan> spans = chunkText(text, 800, 200);
            List<Chunk> chunkList = new ArrayList<>();

            for (int i = 0; i < spans.size(); i++) {
                TextSpan span = spans.get(i);
                Chunk c = new Chunk();
                c.setDocumentId(id);
                c.setChunkIndex(i);
                c.setText(text.substring(span.start(), span.end()));
                c.setCharStart(span.start());
                c.setCharEnd(span.end());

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

    /** Character range [start, end) of a chunk inside the extracted text. */
    record TextSpan(int start, int end) {}

    /**
     * Splits the text into windows of {@code chunkWords} words that overlap by
     * {@code overlap} words, and returns each window's real character offsets
     * in the original text (the previous version stored i * 600, a word count).
     */
    static List<TextSpan> chunkText(String text, int chunkWords, int overlap) {
        List<Integer> starts = new ArrayList<>();
        List<Integer> ends = new ArrayList<>();
        Matcher m = WORD.matcher(text);
        while (m.find()) {
            starts.add(m.start());
            ends.add(m.end());
        }

        List<TextSpan> spans = new ArrayList<>();
        int step = Math.max(1, chunkWords - overlap);
        for (int i = 0; i < starts.size(); i += step) {
            int last = Math.min(starts.size(), i + chunkWords) - 1;
            spans.add(new TextSpan(starts.get(i), ends.get(last)));
            if (last == starts.size() - 1) {
                break;
            }
        }
        return spans;
    }

    private static final Pattern WORD = Pattern.compile("\\S+");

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
                if (tessDataPath != null && !tessDataPath.isBlank()) {
                    tesseract.setDatapath(tessDataPath);
                }
                tesseract.setLanguage(ocrLanguage);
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