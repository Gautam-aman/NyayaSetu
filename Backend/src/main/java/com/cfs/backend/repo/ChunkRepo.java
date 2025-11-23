package com.cfs.backend.repo;

import com.cfs.backend.entitites.Chunk;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChunkRepo extends JpaRepository<Chunk, Long> {
    List<Chunk> findByDocumentId(Long documentId);
}
