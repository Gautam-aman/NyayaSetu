package com.cfs.backend.service;

import com.cfs.backend.entitites.Document;
import com.cfs.backend.repo.DocumentRepo;
import org.apache.commons.io.FilenameUtils;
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

    private final String basePath = "/data/nyaysetu/files"; //can also be configured// in app.yml

    public IngestService(DocumentRepo documentRepo, IngestWorker ingestWorker) {
        this.documentRepo = documentRepo;
        this.ingestWorker = ingestWorker;
    }

    public Document storeAndEnqueue(MultipartFile file)  throws IOException {
        Files.createDirectories(Path.of(basePath));
        String fileName = UUID.randomUUID().toString() + "-" + file.getOriginalFilename();;
        Path dst = Paths.get(basePath).resolve(fileName);
        file.transferTo(dst.toFile());
        Document document = new Document();
        document.setTitle(file.getOriginalFilename());
        document.setFilePath(dst.toString());
        document.setStatus("PENDING");
        document.setDate(LocalDate.now());
        documentRepo.save(document);
        // We can also use amazon s3 or minIo for cloud file storage
        ingestWorker.processDocumentAsync(document.getId(), dst.toAbsolutePath().toString());
        return document;
    }


}
