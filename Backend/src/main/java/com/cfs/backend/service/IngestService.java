package com.cfs.backend.service;

import com.cfs.backend.entitites.Document;
import com.cfs.backend.repo.DocumentRepo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class IngestService {

    private final DocumentRepo documentRepo;
    private final IngestWorker ingestWorker;
    private final Path uploadPath;

    public IngestService(DocumentRepo documentRepo,
                         IngestWorker ingestWorker,
                         @Value("${nyaysetu.upload-dir:data/nyaysetu/files}") String uploadDir) {
        this.documentRepo = documentRepo;
        this.ingestWorker = ingestWorker;
        this.uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /**
     * Stores the upload and queues it for indexing. If the same file (by SHA-256)
     * was already uploaded and did not fail, the existing document is returned
     * instead of indexing it again, so search results are not filled with
     * duplicate passages.
     */
    public Document storeAndEnqueue(MultipartFile file) throws IOException {
        Files.createDirectories(uploadPath);

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.pdf";
        String safeName = Paths.get(originalName).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
        Path dst = uploadPath.resolve(UUID.randomUUID() + "-" + safeName);

        String contentHash = copyAndHash(file, dst);

        Optional<Document> existing = documentRepo.findFirstByContentHashAndStatusNot(contentHash, "FAILED");
        if (existing.isPresent()) {
            Files.deleteIfExists(dst);
            return existing.get();
        }

        Document document = new Document();
        document.setTitle(originalName);
        document.setFilePath(dst.toString());
        document.setContentHash(contentHash);
        document.setStatus("PENDING");
        document.setDate(LocalDate.now());
        documentRepo.save(document);

        ingestWorker.processDocumentAsync(document.getId(), dst.toString());

        return document;
    }

    private String copyAndHash(MultipartFile file, Path dst) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new DigestInputStream(file.getInputStream(), digest)) {
                Files.copy(in, dst, StandardCopyOption.REPLACE_EXISTING);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public Document getDocument(Long id) {
        return documentRepo.findById(id).orElse(null);
    }

    public java.util.List<Document> getAllDocuments() {
        return documentRepo.findAll();
    }
}
