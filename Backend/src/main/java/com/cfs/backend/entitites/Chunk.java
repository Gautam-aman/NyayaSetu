package com.cfs.backend.entitites;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "chunk")
public class Chunk {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long documentId;
    @Column(length = 10000)
    private String text;
    private Integer chunkIndex;
    private Integer charStart;
    private Integer charEnd;
    private String vectorId; // id in vector db
}
