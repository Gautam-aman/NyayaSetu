package com.cfs.backend.service;

import com.cfs.backend.entitites.Document;
import com.cfs.backend.repo.DocumentRepo;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class IngestService {

    private final DocumentRepo documentRepo;
    private final IngestWorker ingestWorker;


    private final String basePath = "data/nyaysetu/files";

    public IngestService(DocumentRepo documentRepo, IngestWorker ingestWorker) {
        this.documentRepo = documentRepo;
        this.ingestWorker = ingestWorker;
    }

    public Document storeAndEnqueue(MultipartFile file) throws IOException {

        Path uploadPath = Paths.get(basePath).toAbsolutePath().normalize();


        Files.createDirectories(uploadPath);

        String fileName = UUID.randomUUID().toString() + "-" + file.getOriginalFilename();

        Path dst = uploadPath.resolve(fileName);

        file.transferTo(dst.toFile());

        Document document = new Document();
        document.setTitle(file.getOriginalFilename());
        document.setFilePath(dst.toString());
        document.setStatus("PENDING");
        document.setDate(LocalDate.now());
        documentRepo.save(document);

        ingestWorker.processDocumentAsync(document.getId(), dst.toString());

        return document;
    }

    public Document getDocument(Long id) {
        return documentRepo.findById(id).orElse(null);
    }

    public java.util.List<Document> getAllDocuments() {
        return documentRepo.findAll();
    }
}