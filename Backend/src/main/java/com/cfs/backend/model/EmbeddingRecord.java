package com.cfs.backend.model;

import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
public class EmbeddingRecord {
    private String chunk_id;
    private List<Double> embedding;
    private Map<String, Object> metadata;
    private String text;
}
