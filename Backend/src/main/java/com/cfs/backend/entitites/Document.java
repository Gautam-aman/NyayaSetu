package com.cfs.backend.entitites;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "documents")
@Getter
@Setter
public class Document {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String court ;
    @Column(columnDefinition = "TEXT")
    private String errorMessage;
    private LocalDate date;
    private String filePath; // will try to upload it into local or any s3 path(We can use minIo for s3 like environment)
    private String status; // either pending processing or completed
}
