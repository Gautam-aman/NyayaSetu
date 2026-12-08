package com.cfs.backend.repo;

import com.cfs.backend.entitites.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DocumentRepo extends JpaRepository<Document, Long> {

    Optional<Document> findFirstByContentHashAndStatusNot(String contentHash, String status);
}
