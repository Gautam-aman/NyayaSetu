package com.cfs.backend.repo;

import com.cfs.backend.entitites.Chunk;
import com.cfs.backend.entitites.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRepo extends JpaRepository<Document, Long> {
}
