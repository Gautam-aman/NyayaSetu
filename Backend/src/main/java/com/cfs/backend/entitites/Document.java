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
    private String filePath;
    private String status;
    @Column(length = 64)
    private String contentHash;
}
