package com.cfs.backend.controller;

import com.cfs.backend.service.IngestService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/ingest")
public class IngestController {

    private final IngestService ingestService;

    public IngestController(IngestService ingestService) {
        this.ingestService = ingestService;
    }

    @PostMapping("/upload")
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file) throws IOException {
        var res = ingestService.storeAndEnqueue(file);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/status/{id}")
    public ResponseEntity<?> getStatus(@PathVariable("id") Long id) {
        var doc = ingestService.getDocument(id);
        if (doc == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(doc);
    }

    @GetMapping("/documents")
    public ResponseEntity<?> getAllDocuments() {
        return ResponseEntity.ok(ingestService.getAllDocuments());
    }
}
