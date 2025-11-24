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
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class IngestWorker {

    private final DocumentRepo documentRepo;
    private final ChunkRepo chunkRepo;
    private final EmbeddingService embeddingService;

    public IngestWorker(DocumentRepo docRepo, ChunkRepo chunkRepo, EmbeddingService embeddingService){
        this.documentRepo = docRepo;
        this.chunkRepo = chunkRepo;
        this.embeddingService = embeddingService;
    }

    public void processDocumentAsync(Long id, String filePath) {
        try{
            Document doc = documentRepo.findById(id).orElseThrow();
            doc.setStatus("PROCESSING");
            documentRepo.save(doc);
            String text = extractText(filePath);
            // can be improved with
            List<String> chunks = chunkText(text , 800 , 200);
            List<Chunk> chunkList = new ArrayList<>();
            for(int i = 0; i < chunks.size(); i++){
                Chunk c = new Chunk();
                c.setDocumentId(id);
                c.setChunkIndex(i);
                c.setText(chunks.get(i));
                c.setCharStart(i * 600); // char positions are approximate here
                c.setCharEnd(i * 600 + chunks.get(i).length());
                chunkRepo.save(c);
                chunkList.add(c);
            }
            embeddingService.embedAndStoreChunks(chunkList);
            doc.setStatus("COMPLETE");
            documentRepo.save(doc);
        }
        catch(Exception ex){
            System.out.println(ex.getMessage());
            Document doc = documentRepo.findById(id).orElseThrow();
            doc.setStatus("PENDING");
            documentRepo.save(doc);
        }

    }

    private List<String> chunkText(String text, int chunkTokens, int overlap) {
        String[] words = text.split("\\s+");
        List<String> chunks = new ArrayList<>();
        int step = Math.max(1, chunkTokens - overlap);
        for (int i = 0; i < words.length; i += step){
            int end = Math.min(words.length, i + chunkTokens);
            String chunk = String.join(" ", java.util.Arrays.copyOfRange(words, i, end));
            chunks.add(chunk);
        }
        return chunks;
    }

    private String extractText(String filePath) throws IOException  , TikaException  , TesseractException {
        File file = new File(filePath);
        Tika tika = new Tika();
        String text = tika.parseToString(file);
        if (looksLikeScanned(text)) {
            ITesseract tesseract = new Tesseract(); // used for scanned text
            String ocrText = tesseract.doOCR(file);
            return ocrText;
        }
        return text;
    }

    private boolean looksLikeScanned(String text) {
        return text==null ||text.trim().length() < 200;
    }

}
